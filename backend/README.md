# Archived Express prototype — do not deploy

Active backend foundation is in [functions](../functions/). This Express code is retained for history: business routes return 501; only health returns 200. It includes a removed Google Drive route. Do not use it as the Android API or deploy it.

Backend REST API dùng Node.js và Express. Các endpoint AI và Drive hiện là stub; chưa xử lý nghiệp vụ.

## Chạy local

Yêu cầu Node.js 20 trở lên.

```powershell
npm install
Copy-Item .env.example .env
npm run dev
```

Điền cấu hình local cần thiết vào `.env`; không đưa secret vào Git.

## Endpoint hiện có

| Method | Path | Trạng thái |
| --- | --- | --- |
| GET | `/health` | Trả `{ "status": "ok" }`, không cần xác thực |
| POST | `/api/ai/deadline-scan` | Stub 501, qua middleware xác thực |
| POST | `/api/ai/wbs` | Stub 501, qua middleware xác thực |
| POST | `/api/ai/chat-digest` | Stub 501, qua middleware xác thực |
| POST | `/api/ai/summary` | Stub 501, qua middleware xác thực |
| POST | `/api/ai/quiz` | Stub 501, qua middleware xác thực |
| POST | `/api/ai/report-insight` | Stub 501, qua middleware xác thực |
| POST | `/api/ai/risk-radar` | Stub 501, qua middleware xác thực |
| POST | `/api/ai/tutor` | Stub 501, qua middleware xác thực |
| ANY | `/api/drive/*` | Stub 501, qua middleware xác thực |
| POST | `/api/sepay/webhook` | Stub 501, chưa xác thực webhook |

Không đặt Gemini API key trong app Android; mọi lệnh gọi AI phải đi qua backend.
