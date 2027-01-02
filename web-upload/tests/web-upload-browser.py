import asyncio
import json
import os
from pathlib import Path

from playwright.async_api import async_playwright, expect


async def sign_in(page, account):
    await page.locator("#emailInput").fill(account["email"])
    await page.locator("#passwordInput").fill(account["password"])
    await page.locator("#loginForm button[type=submit]").click()
    await expect(page.locator("#userEmail")).to_have_text(account["email"])
    await expect(page.locator("#courseSelect")).to_have_value("algorithms")


def upload(name):
    return {"name": name, "mimeType": "text/plain", "buffer": b"UniFlow browser fixture"}


async def main():
    accounts = json.loads(os.environ["UNIFLOW_BROWSER_ACCOUNTS"])
    async with async_playwright() as playwright:
        browser = await playwright.chromium.launch()
        page = await browser.new_page()
        await page.goto("http://127.0.0.1:8787/?mode=firebase-emulator")
        await sign_in(page, accounts["a"])
        await page.locator("#fileInput").set_input_files(upload("browser-ready.txt"))
        await expect(page.locator("#documentList .doc-row__name")).to_contain_text(
            ["browser-ready.txt", "local-web.txt"], timeout=15000,
        )

        evidence = os.environ.get("UNIFLOW_PR_WEB_SCREENSHOT")
        if evidence:
            await page.screenshot(path=evidence, full_page=True)

        put_requested = asyncio.Event()
        release_put = asyncio.Event()

        async def pause_upload(route):
            put_requested.set()
            await release_put.wait()
            await route.abort()

        await page.route("**/storage/v1/object/upload/sign/**", pause_upload)
        await page.locator("#fileInput").set_input_files(upload("browser-interrupted.txt"))
        try:
            await asyncio.wait_for(put_requested.wait(), timeout=15)
            await page.locator("#logoutBtn").click()
            await sign_in(page, accounts["b"])
            await expect(page.locator("#uploadQueueList li")).to_have_count(0)
            await expect(page.locator("#documentList li")).to_have_count(0)
        finally:
            release_put.set()
        await page.unroute_all(behavior="wait")
        await page.locator("#logoutBtn").click()
        await sign_in(page, accounts["a"])
        await expect(page.locator("#documentList .doc-row__name")).to_contain_text(
            ["browser-ready.txt", "local-web.txt"], timeout=10000,
        )

        if os.environ.get("UNIFLOW_RUN_CROSS_CLIENT_PDF") == "1":
            pdf = Path(__file__).resolve().parents[2] / "android/app/src/main/assets/mock/sample_lecture.pdf"
            finalize_keys = []
            puts = 0

            async def count_put(route):
                nonlocal puts
                puts += 1
                assert not route.request.headers.get("authorization")
                await route.continue_()

            async def lose_first_finalize_response(route):
                finalize_keys.append(route.request.headers["idempotency-key"])
                response = await route.fetch()
                assert response.ok
                if len(finalize_keys) == 1:
                    # Storage and Firestore have really committed; only the client
                    # response is lost. Retry must reuse the key and skip the PUT.
                    await route.fulfill(status=503, json={"error": {"code": "UNAVAILABLE", "retryable": True}})
                else:
                    await route.fulfill(response=response)
                await response.dispose()

            await page.route("**/storage/v1/object/upload/sign/**", count_put)
            await page.route("**/v1/files/finalize", lose_first_finalize_response)
            await page.locator("#fileInput").set_input_files({
                "name": "cross-client-pinned-v1.pdf",
                "mimeType": "application/pdf",
                "buffer": pdf.read_bytes(),
            })
            retry = page.locator("#uploadQueueList").get_by_role("button", name="Thử lại")
            await expect(retry).to_have_count(1, timeout=30000)
            await retry.click()
            await expect(page.locator("#documentList .doc-row__name").filter(has_text=
                "cross-client-pinned-v1.pdf"
            )).to_have_count(1, timeout=30000)
            assert len(finalize_keys) == 2 and finalize_keys[0] == finalize_keys[1]
            assert puts == 1
            await page.unroute_all(behavior="wait")
            evidence_dir = os.environ.get("UNIFLOW_PR_CROSS_CLIENT_EVIDENCE_DIR")
            if evidence_dir:
                await page.screenshot(path=str(Path(evidence_dir) / "tv2-cross-client-web-pdf.png"), full_page=True)
            await page.locator("#logoutBtn").click()
            await sign_in(page, accounts["b"])
            await expect(page.locator("#documentList li")).to_have_count(0)
            await expect(page.locator("#uploadQueueList li")).to_have_count(0)
            print("PASS Chromium PDF: real owner v1, lost-finalize response retry (one PUT), account B empty")

        await browser.close()
    print("PASS Chromium: uploaded to real local Storage and switched accounts during signed PUT")


if __name__ == "__main__":
    asyncio.run(main())
