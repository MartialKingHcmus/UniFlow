raise SystemExit("Archived generator. Static handbook is canonical. See README.md.")
import os

repo_root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
output_path = os.path.join(
    repo_root, "docs", "reports", "generated_report_part1.html"
)

html_parts = []

# Part 1: Head, Styles, Scripts
part1 = """<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>UniFlow – Kế Hoạch Triển Khai, Phân Công Nhiệm Vụ & Quy Chuẩn Phát Triển</title>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@300;400;500;600;700;800&family=JetBrains+Mono:wght@400;500;600&display=swap" rel="stylesheet">
    <style>
        :root {
            --primary: #4f46e5;
            --primary-dark: #3730a3;
            --primary-light: #eef2ff;
            --secondary: #0d9488;
            --secondary-light: #f0fdfa;
            --accent: #f59e0b;
            --accent-light: #fffbeb;
            --danger: #ef4444;
            --danger-light: #fef2f2;
            --success: #10b981;
            --success-light: #ecfdf5;
            --dark: #0f172a;
            --dark-surface: #1e293b;
            --text-main: #1e293b;
            --text-muted: #64748b;
            --border: #e2e8f0;
            --border-light: #f1f5f9;
            --bg-page: #f8fafc;
            --bg-card: #ffffff;
            --radius-sm: 8px;
            --radius-md: 12px;
            --radius-lg: 16px;
            --radius-xl: 24px;
            --shadow-sm: 0 1px 3px rgba(0,0,0,0.05);
            --shadow-md: 0 4px 6px -1px rgba(0,0,0,0.07), 0 2px 4px -2px rgba(0,0,0,0.05);
            --shadow-lg: 0 10px 15px -3px rgba(0,0,0,0.08), 0 4px 6px -4px rgba(0,0,0,0.04);
        }

        * {
            box-sizing: border-box;
            margin: 0;
            padding: 0;
        }

        body {
            font-family: 'Plus Jakarta Sans', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
            background-color: var(--bg-page);
            color: var(--text-main);
            line-height: 1.6;
            font-size: 14.5px;
            -webkit-font-smoothing: antialiased;
        }

        /* Top Sticky Header */
        .header-sticky {
            position: sticky;
            top: 0;
            z-index: 1000;
            background: rgba(255, 255, 255, 0.95);
            backdrop-filter: blur(12px);
            border-bottom: 1px solid var(--border);
            box-shadow: var(--shadow-sm);
            padding: 10px 24px;
            display: flex;
            align-items: center;
            justify-content: space-between;
            gap: 16px;
        }

        .header-brand {
            display: flex;
            align-items: center;
            gap: 12px;
        }

        .logo-icon {
            width: 38px;
            height: 38px;
            background: linear-gradient(135deg, var(--primary), var(--secondary));
            color: white;
            border-radius: var(--radius-sm);
            display: flex;
            align-items: center;
            justify-content: center;
            font-weight: 800;
            font-size: 18px;
            box-shadow: 0 2px 8px rgba(79, 70, 229, 0.3);
        }

        .brand-text h1 {
            font-size: 16px;
            font-weight: 700;
            color: var(--dark);
            line-height: 1.2;
        }

        .brand-text p {
            font-size: 11.5px;
            color: var(--text-muted);
        }

        .header-nav {
            display: flex;
            align-items: center;
            gap: 6px;
            overflow-x: auto;
            max-width: 55%;
            padding: 4px 0;
        }

        .nav-link {
            text-decoration: none;
            font-size: 12.5px;
            font-weight: 600;
            color: var(--text-muted);
            padding: 6px 12px;
            border-radius: 20px;
            white-space: nowrap;
            transition: all 0.2s ease;
            background: transparent;
        }

        .nav-link:hover, .nav-link.active {
            color: var(--primary);
            background: var(--primary-light);
        }

        .header-actions {
            display: flex;
            align-items: center;
            gap: 10px;
        }

        .btn-print {
            display: inline-flex;
            align-items: center;
            gap: 8px;
            background: linear-gradient(135deg, #4f46e5, #4338ca);
            color: white;
            font-size: 13px;
            font-weight: 600;
            padding: 8px 18px;
            border-radius: 20px;
            border: none;
            cursor: pointer;
            box-shadow: 0 2px 10px rgba(79, 70, 229, 0.25);
            transition: all 0.2s;
        }

        .btn-print:hover {
            transform: translateY(-1px);
            box-shadow: 0 4px 14px rgba(79, 70, 229, 0.35);
        }

        /* Container Layout */
        .container {
            max-width: 1280px;
            margin: 0 auto;
            padding: 24px 20px 80px;
        }

        /* Hero Banner */
        .hero {
            background: linear-gradient(135deg, #1e1b4b 0%, #0f172a 100%);
            color: white;
            border-radius: var(--radius-xl);
            padding: 40px;
            margin-bottom: 32px;
            box-shadow: var(--shadow-lg);
            position: relative;
            overflow: hidden;
        }

        .hero::before {
            content: "";
            position: absolute;
            top: -50%;
            right: -20%;
            width: 400px;
            height: 400px;
            background: radial-gradient(circle, rgba(99, 102, 241, 0.25) 0%, transparent 70%);
            border-radius: 50%;
        }

        .hero-badge {
            display: inline-flex;
            align-items: center;
            gap: 6px;
            background: rgba(255, 255, 255, 0.12);
            backdrop-filter: blur(8px);
            padding: 6px 14px;
            border-radius: 20px;
            font-size: 12px;
            font-weight: 600;
            color: #c7d2fe;
            margin-bottom: 16px;
            border: 1px solid rgba(255, 255, 255, 0.15);
        }

        .hero-title {
            font-size: 32px;
            font-weight: 800;
            letter-spacing: -0.5px;
            margin-bottom: 12px;
            line-height: 1.25;
            background: linear-gradient(135deg, #ffffff 60%, #cbd5e1 100%);
            -webkit-background-clip: text;
            -webkit-text-fill-color: transparent;
        }

        .hero-subtitle {
            font-size: 16px;
            color: #94a3b8;
            max-width: 800px;
            margin-bottom: 28px;
            line-height: 1.6;
        }

        .hero-stats {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
            gap: 16px;
            border-top: 1px solid rgba(255, 255, 255, 0.1);
            padding-top: 24px;
        }

        .stat-card {
            background: rgba(255, 255, 255, 0.05);
            border-radius: var(--radius-md);
            padding: 14px 18px;
            border: 1px solid rgba(255, 255, 255, 0.08);
        }

        .stat-num {
            font-size: 24px;
            font-weight: 800;
            color: #818cf8;
            margin-bottom: 2px;
        }

        .stat-label {
            font-size: 12px;
            color: #94a3b8;
            font-weight: 500;
        }

        /* Value Pillars */
        .pillars-grid {
            display: grid;
            grid-template-columns: repeat(3, 1fr);
            gap: 18px;
            margin-bottom: 32px;
        }

        .pillar-card {
            background: var(--bg-card);
            border: 1px solid var(--border);
            border-radius: var(--radius-lg);
            padding: 22px;
            box-shadow: var(--shadow-sm);
            transition: all 0.2s;
        }

        .pillar-card:hover {
            transform: translateY(-2px);
            box-shadow: var(--shadow-md);
        }

        .pillar-icon {
            width: 44px;
            height: 44px;
            border-radius: var(--radius-md);
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 22px;
            margin-bottom: 14px;
        }

        .pillar-icon.study { background: #e0e7ff; color: #4338ca; }
        .pillar-icon.team { background: #f0fdf4; color: #15803d; }
        .pillar-icon.prod { background: #fff7ed; color: #c2410c; }

        .pillar-title {
            font-size: 16px;
            font-weight: 700;
            color: var(--dark);
            margin-bottom: 6px;
        }

        .pillar-desc {
            font-size: 13px;
            color: var(--text-muted);
            line-height: 1.5;
        }

        /* Section Headings */
        .section {
            margin-bottom: 48px;
        }

        .section-header {
            display: flex;
            align-items: center;
            justify-content: space-between;
            margin-bottom: 20px;
            padding-bottom: 12px;
            border-bottom: 2px solid var(--border);
        }

        .section-title {
            font-size: 22px;
            font-weight: 800;
            color: var(--dark);
            display: flex;
            align-items: center;
            gap: 12px;
        }

        .section-tag {
            font-size: 12px;
            font-weight: 600;
            padding: 4px 10px;
            border-radius: 12px;
            background: var(--primary-light);
            color: var(--primary);
        }

        /* Summary Matrix Table */
        .table-responsive {
            overflow-x: auto;
            border-radius: var(--radius-lg);
            box-shadow: var(--shadow-sm);
            border: 1px solid var(--border);
            background: var(--bg-card);
            margin-bottom: 24px;
        }

        table {
            width: 100%;
            border-collapse: collapse;
            text-align: left;
            font-size: 13.5px;
        }

        th {
            background: #f1f5f9;
            color: var(--dark);
            font-weight: 700;
            padding: 14px 16px;
            border-bottom: 2px solid var(--border);
            white-space: nowrap;
        }

        td {
            padding: 14px 16px;
            border-bottom: 1px solid var(--border);
            vertical-align: top;
        }

        tr:last-child td {
            border-bottom: none;
        }

        tr:hover td {
            background-color: #f8fafc;
        }

        /* Badges & Tags */
        .badge {
            display: inline-flex;
            align-items: center;
            gap: 4px;
            font-size: 11px;
            font-weight: 700;
            padding: 3px 8px;
            border-radius: 6px;
            text-transform: uppercase;
            letter-spacing: 0.3px;
        }

        .badge-p0 { background: #fee2e2; color: #b91c1c; border: 1px solid #fca5a5; }
        .badge-p1 { background: #fef3c7; color: #b45309; border: 1px solid #fde68a; }
        .badge-p2 { background: #e0e7ff; color: #4338ca; border: 1px solid #c7d2fe; }

        .badge-ai-high { background: #dcfce7; color: #15803d; border: 1px solid #86efac; }
        .badge-ai-fair { background: #e0f2fe; color: #0369a1; border: 1px solid #7dd3fc; }
        .badge-ai-med { background: #fef3c7; color: #b45309; border: 1px solid #fde68a; }

        .badge-role { background: #f1f5f9; color: #475569; border: 1px solid #cbd5e1; }
        .badge-package { font-family: 'JetBrains Mono', monospace; font-size: 11px; background: #e2e8f0; color: #334155; }

        /* Member Detail Cards */
        .member-block {
            background: var(--bg-card);
            border: 1px solid var(--border);
            border-radius: var(--radius-xl);
            padding: 28px;
            margin-bottom: 36px;
            box-shadow: var(--shadow-sm);
            page-break-inside: avoid;
        }

        .member-header {
            display: flex;
            align-items: flex-start;
            justify-content: space-between;
            gap: 16px;
            padding-bottom: 18px;
            margin-bottom: 22px;
            border-bottom: 1px solid var(--border);
        }

        .member-meta {
            display: flex;
            align-items: center;
            gap: 14px;
        }

        .member-avatar {
            width: 48px;
            height: 48px;
            border-radius: var(--radius-md);
            background: linear-gradient(135deg, var(--primary), var(--secondary));
            color: white;
            font-size: 18px;
            font-weight: 800;
            display: flex;
            align-items: center;
            justify-content: center;
            box-shadow: var(--shadow-sm);
        }

        .member-info h3 {
            font-size: 18px;
            font-weight: 800;
            color: var(--dark);
            display: flex;
            align-items: center;
            gap: 10px;
        }

        .member-info p {
            font-size: 13px;
            color: var(--text-muted);
            margin-top: 2px;
        }

        /* Screen Grid */
        .screens-grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(360px, 1fr));
            gap: 18px;
            margin-bottom: 24px;
        }

        .screen-card {
            background: #ffffff;
            border: 1px solid var(--border);
            border-radius: var(--radius-lg);
            padding: 18px;
            box-shadow: var(--shadow-sm);
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            position: relative;
        }

        .screen-card.elevated {
            border-left: 4px solid var(--secondary);
            background: linear-gradient(to right, rgba(13, 148, 136, 0.02), #ffffff);
        }

        .screen-top {
            display: flex;
            align-items: center;
            justify-content: space-between;
            margin-bottom: 10px;
        }

        .screen-title {
            font-size: 15px;
            font-weight: 700;
            color: var(--dark);
        }

        .screen-feature-list {
            list-style: none;
            margin: 10px 0;
            font-size: 13px;
        }

        .screen-feature-list li {
            position: relative;
            padding-left: 18px;
            margin-bottom: 6px;
            color: #334155;
            line-height: 1.45;
        }

        .screen-feature-list li::before {
            content: "•";
            position: absolute;
            left: 4px;
            color: var(--primary);
            font-weight: bold;
        }

        .screen-flow {
            background: #f8fafc;
            border-radius: var(--radius-sm);
            padding: 10px 12px;
            margin: 10px 0;
            font-size: 12px;
            border-left: 3px solid #cbd5e1;
        }

        .screen-flow-title {
            font-weight: 700;
            color: var(--dark);
            margin-bottom: 4px;
            display: flex;
            align-items: center;
            gap: 6px;
        }

        .screen-meta {
            margin-top: 12px;
            padding-top: 10px;
            border-top: 1px dashed var(--border);
            display: flex;
            flex-wrap: wrap;
            gap: 6px;
            font-size: 11.5px;
            color: var(--text-muted);
        }

        /* AI Dedicated Box */
        .ai-dedicated-box {
            background: linear-gradient(135deg, #f8faff 0%, #f0fdfa 100%);
            border: 1.5px solid #a5b4fc;
            border-radius: var(--radius-lg);
            padding: 22px;
            margin-top: 20px;
            position: relative;
        }

        .ai-box-badge {
            position: absolute;
            top: -12px;
            left: 20px;
            background: linear-gradient(135deg, #4f46e5, #0d9488);
            color: white;
            font-size: 11.5px;
            font-weight: 700;
            padding: 3px 12px;
            border-radius: 12px;
            box-shadow: 0 2px 6px rgba(79, 70, 229, 0.25);
            display: flex;
            align-items: center;
            gap: 6px;
        }

        .ai-title {
            font-size: 16px;
            font-weight: 800;
            color: #1e1b4b;
            margin-top: 6px;
            margin-bottom: 8px;
            display: flex;
            align-items: center;
            justify-content: space-between;
        }

        .ai-grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
            gap: 16px;
            margin-top: 14px;
        }

        .ai-card {
            background: white;
            border: 1px solid rgba(165, 180, 252, 0.4);
            border-radius: var(--radius-md);
            padding: 14px;
        }

        .ai-card-title {
            font-size: 12.5px;
            font-weight: 700;
            color: var(--primary-dark);
            margin-bottom: 6px;
            text-transform: uppercase;
            letter-spacing: 0.3px;
        }

        .ai-card p, .ai-card li {
            font-size: 12.5px;
            color: #334155;
            line-height: 1.45;
        }

        .ai-doc-link {
            display: inline-flex;
            align-items: center;
            gap: 6px;
            font-size: 12px;
            font-family: 'JetBrains Mono', monospace;
            color: var(--primary);
            text-decoration: none;
            background: #eef2ff;
            padding: 4px 10px;
            border-radius: 6px;
            margin-top: 6px;
            transition: all 0.2s;
            word-break: break-all;
        }

        .ai-doc-link:hover {
            background: #e0e7ff;
            text-decoration: underline;
        }

        /* Callout Alerts */
        .callout {
            border-radius: var(--radius-md);
            padding: 16px 20px;
            margin: 18px 0;
            display: flex;
            gap: 14px;
            align-items: flex-start;
        }

        .callout-icon {
            font-size: 20px;
            flex-shrink: 0;
            margin-top: 2px;
        }

        .callout-body h4 {
            font-size: 14px;
            font-weight: 700;
            margin-bottom: 4px;
        }

        .callout-body p, .callout-body ul {
            font-size: 13px;
            line-height: 1.5;
        }

        .callout-info { background: #f0f9ff; border-left: 4px solid #0284c7; color: #0369a1; }
        .callout-info .callout-body h4 { color: #0c4a6e; }

        .callout-warning { background: #fffbeb; border-left: 4px solid #f59e0b; color: #b45309; }
        .callout-warning .callout-body h4 { color: #78350f; }

        .callout-danger { background: #fef2f2; border-left: 4px solid #ef4444; color: #b91c1c; }
        .callout-danger .callout-body h4 { color: #7f1d1d; }

        .callout-success { background: #ecfdf5; border-left: 4px solid #10b981; color: #047857; }
        .callout-success .callout-body h4 { color: #064e3b; }

        /* Flow Steps Visualizer */
        .flow-steps {
            display: flex;
            flex-wrap: wrap;
            gap: 8px;
            margin: 14px 0;
            align-items: center;
        }

        .flow-step {
            background: white;
            border: 1px solid var(--border);
            padding: 8px 14px;
            border-radius: 20px;
            font-size: 12px;
            font-weight: 600;
            color: var(--dark);
            display: flex;
            align-items: center;
            gap: 6px;
            box-shadow: var(--shadow-sm);
        }

        .flow-step-num {
            width: 20px;
            height: 20px;
            background: var(--primary);
            color: white;
            border-radius: 50%;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 11px;
            font-weight: 700;
        }

        .flow-arrow {
            color: #94a3b8;
            font-weight: bold;
        }

        /* Code Blocks */
        pre, code {
            font-family: 'JetBrains Mono', monospace;
            font-size: 12px;
        }

        pre {
            background: #0f172a;
            color: #e2e8f0;
            padding: 14px 18px;
            border-radius: var(--radius-md);
            overflow-x: auto;
            margin: 12px 0;
            line-height: 1.5;
        }

        /* Search Filter Box */
        .filter-box {
            margin-bottom: 24px;
            display: flex;
            align-items: center;
            gap: 12px;
            background: white;
            border: 1px solid var(--border);
            padding: 10px 18px;
            border-radius: 30px;
            box-shadow: var(--shadow-sm);
        }

        .filter-input {
            border: none;
            outline: none;
            font-size: 14px;
            width: 100%;
            font-family: inherit;
        }

        /* Footer */
        footer {
            text-align: center;
            padding: 40px 0;
            color: var(--text-muted);
            font-size: 13px;
            border-top: 1px solid var(--border);
            margin-top: 60px;
        }

        /* Print Media Styles */
        @media print {
            body {
                background: white !important;
                color: black !important;
                font-size: 11pt;
            }

            .header-sticky, .btn-print, .filter-box, .nav-link, .header-actions {
                display: none !important;
            }

            .container {
                max-width: 100% !important;
                padding: 0 !important;
                margin: 0 !important;
            }

            .hero {
                background: #1e1b4b !important;
                color: white !important;
                -webkit-print-color-adjust: exact !important;
                print-color-adjust: exact !important;
                padding: 24px !important;
                margin-bottom: 20px !important;
            }

            .hero-badge, .stat-card {
                border: 1px solid rgba(255, 255, 255, 0.3) !important;
            }

            .member-block, .screen-card, .ai-dedicated-box, .pillar-card {
                break-inside: avoid !important;
                page-break-inside: avoid !important;
                box-shadow: none !important;
                border: 1px solid #ccc !important;
                margin-bottom: 16px !important;
            }

            .table-responsive {
                border: 1px solid #ccc !important;
                box-shadow: none !important;
            }

            th, td {
                padding: 8px 10px !important;
                font-size: 9pt !important;
            }

            th {
                background: #f1f5f9 !important;
                -webkit-print-color-adjust: exact !important;
                print-color-adjust: exact !important;
            }

            .badge {
                border: 1px solid #666 !important;
                -webkit-print-color-adjust: exact !important;
                print-color-adjust: exact !important;
            }

            .screens-grid {
                grid-template-columns: repeat(2, 1fr) !important;
                gap: 12px !important;
            }

            @page {
                size: A4;
                margin: 12mm 10mm 15mm 10mm;
            }
        }
    </style>
</head>
<body>

    <!-- Sticky Header -->
    <header class="header-sticky">
        <div class="header-brand">
            <div class="logo-icon">UF</div>
            <div class="brand-text">
                <h1>UniFlow Specs & Work Plan</h1>
                <p>Kế hoạch triển khai & Quy tắc phát triển song song (5 Thành viên)</p>
            </div>
        </div>
        <nav class="header-nav">
            <a href="#tong-quan" class="nav-link">Tổng quan</a>
            <a href="#tv1" class="nav-link">TV1: Academic</a>
            <a href="#tv2" class="nav-link">TV2: AI Learning</a>
            <a href="#tv3" class="nav-link">TV3: Projects</a>
            <a href="#tv4" class="nav-link">TV4: Collab</a>
            <a href="#tv5" class="nav-link">TV5: Progress</a>
            <a href="#he-thong" class="nav-link">Hệ thống & Cà phê</a>
            <a href="#danh-gia-ai" class="nav-link">Đánh giá AI</a>
            <a href="#quy-tac-git" class="nav-link">Quy tắc Merge Code</a>
            <a href="#milestones" class="nav-link">Milestones</a>
        </nav>
        <div class="header-actions">
            <button class="btn-print" onclick="window.print()">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9V2h12v7"></path><path d="M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2"></path><rect x="6" y="14" width="12" height="8"></rect></svg>
                Tải xuống PDF / In
            </button>
        </div>
    </header>

    <div class="container">
"""
html_parts.append(part1)

os.makedirs(os.path.dirname(output_path), exist_ok=True)
with open(output_path, 'w', encoding='utf-8') as f:
    f.write(''.join(html_parts))
print(f'Part 1 written to {output_path}.')
