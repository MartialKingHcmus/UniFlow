import asyncio
import json
import os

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
        await browser.close()
    print("PASS Chromium: uploaded to real local Storage and switched accounts during signed PUT")


if __name__ == "__main__":
    asyncio.run(main())
