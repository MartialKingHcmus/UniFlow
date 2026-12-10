"""
UniFlow Multi-Page Developer Handbook Builder
Generates 6 modern, fully-featured documentation pages based on Baseline v3.1:
1. index.html (Project Overview)
2. members/tv1-academic.html (TV1 - Võ Minh Khoa)
3. members/tv2-learning.html (TV2 - Nguyễn Quốc Nam)
4. members/tv3-project.html (TV3 - Huỳnh Vĩnh An)
5. members/tv4-performance.html (TV4 - Trương Lê Vũ Hoàng)
6. members/tv5-career.html (TV5 - Trần Tiến Đạt)
"""

import os
import re

ROOT_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DOCS_DIR = os.path.join(ROOT_DIR, 'docs')
MEMBERS_DIR = os.path.join(ROOT_DIR, 'members')
ASSETS_DIR = os.path.join(ROOT_DIR, 'assets')
UNIFLOW_ASSETS_DIR = os.path.join(ROOT_DIR, 'uniflow-assets')

os.makedirs(MEMBERS_DIR, exist_ok=True)

def render_topbar(is_member_page=False, page_title=""):
    base_prefix = "../" if is_member_page else ""
    breadcrumb = f"""
      <div class="topbar-breadcrumbs">
        <a href="{base_prefix}index.html">UniFlow</a>
        <span>/</span>
        {"<a href='" + base_prefix + "index.html#team-overview'>Members</a> <span>/</span>" if is_member_page else ""}
        <span class="current">{page_title}</span>
      </div>
    """
    
    return f"""
    <header class="topbar">
      <div class="topbar-left">
        <button class="btn-icon mobile-menu-btn" id="mobile-menu-btn" style="display: none;" aria-label="Open menu">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <line x1="3" y1="12" x2="21" y2="12"></line>
            <line x1="3" y1="6" x2="21" y2="6"></line>
            <line x1="3" y1="18" x2="21" y2="18"></line>
          </svg>
        </button>
        <a href="{base_prefix}index.html" class="brand-badge">
          <div class="brand-icon">UF</div>
          <div class="brand-title">
            <span>UniFlow</span>
            <span class="sub">Developer Handbook</span>
          </div>
        </a>
        {breadcrumb}
      </div>
      <div class="topbar-right">
        <span class="version-pill">
          <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="color: #10b981">
            <polyline points="20 6 9 17 4 12"></polyline>
          </svg>
          Baseline v3.1
        </span>
        <button class="search-trigger-btn" id="search-trigger-btn" title="Tìm kiếm (Ctrl+K)">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <circle cx="11" cy="11" r="8"></circle>
            <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
          </svg>
          <span>Tìm kiếm...</span>
          <span class="kbd-shortcut">Ctrl K</span>
        </button>
        <button class="btn-icon theme-toggle-btn" id="theme-toggle" aria-label="Toggle theme" title="Đổi giao diện">
          <!-- icon will be rendered by theme.js -->
        </button>
      </div>
    </header>
    """

def render_sidebar(active_key="overview"):
    is_member = (active_key != "overview")
    base_prefix = "../" if is_member else ""
    
    return f"""
    <aside class="sidebar" id="sidebar">
      <div>
        <div class="sidebar-section-title">GENERAL</div>
        <ul class="sidebar-nav">
          <li>
            <a href="{base_prefix}index.html" class="sidebar-link {'active' if active_key == 'overview' else ''}">
              <span style="display: flex; align-items: center; gap: 0.5rem;">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <rect x="3" y="3" width="7" height="7"></rect>
                  <rect x="14" y="3" width="7" height="7"></rect>
                  <rect x="14" y="14" width="7" height="7"></rect>
                  <rect x="3" y="14" width="7" height="7"></rect>
                </svg>
                Overview
              </span>
              <span class="badge" style="background: var(--bg-surface-elevated); color: var(--text-muted); font-size: 0.7rem;">74</span>
            </a>
          </li>
        </ul>
      </div>

      <div>
        <div class="sidebar-section-title">MEMBER WORKSPACE</div>
        <div style="display: flex; flex-direction: column; gap: 0.35rem;">
          <a href="{base_prefix}members/tv1-academic.html" class="sidebar-member-card tv1 {'active' if active_key == 'tv1' else ''}">
            <div class="sidebar-member-header">
              <span class="sidebar-member-name">TV1 – Khoa</span>
              <span class="badge badge-p0" style="font-size: 0.65rem; padding: 1px 4px;">11 feats</span>
            </div>
            <span class="sidebar-member-role">Academic Planner & Schedule</span>
          </a>

          <a href="{base_prefix}members/tv2-learning.html" class="sidebar-member-card tv2 {'active' if active_key == 'tv2' else ''}">
            <div class="sidebar-member-header">
              <span class="sidebar-member-name">TV2 – Nam</span>
              <span class="badge badge-p0" style="font-size: 0.65rem; padding: 1px 4px;">12 feats</span>
            </div>
            <span class="sidebar-member-role">AI Learning & Web Upload</span>
          </a>

          <a href="{base_prefix}members/tv3-project.html" class="sidebar-member-card tv3 {'active' if active_key == 'tv3' else ''}">
            <div class="sidebar-member-header">
              <span class="sidebar-member-name">TV3 – An</span>
              <span class="badge badge-p0" style="font-size: 0.65rem; padding: 1px 4px;">18 feats</span>
            </div>
            <span class="sidebar-member-role">Project & Team Kanban</span>
          </a>

          <a href="{base_prefix}members/tv4-performance.html" class="sidebar-member-card tv4 {'active' if active_key == 'tv4' else ''}">
            <div class="sidebar-member-header">
              <span class="sidebar-member-name">TV4 – Hoàng</span>
              <span class="badge badge-p0" style="font-size: 0.65rem; padding: 1px 4px;">16 feats</span>
            </div>
            <span class="sidebar-member-role">Academic Performance & GPA</span>
          </a>

          <a href="{base_prefix}members/tv5-career.html" class="sidebar-member-card tv5 {'active' if active_key == 'tv5' else ''}">
            <div class="sidebar-member-header">
              <span class="sidebar-member-name">TV5 – Đạt</span>
              <span class="badge badge-p0" style="font-size: 0.65rem; padding: 1px 4px;">17 feats</span>
            </div>
            <span class="sidebar-member-role">Student Growth & Opportunity</span>
          </a>
        </div>
      </div>

      <div style="margin-top: auto; padding-top: 1rem; border-top: 1px solid var(--border-subtle); font-size: 0.75rem; color: var(--text-muted);">
        <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 0.5rem;">
          <span>Group 08 · TabToCode</span>
          <span style="color: #10b981">● Active</span>
        </div>
        <div style="display: flex; gap: 0.75rem;">
          <a href="{base_prefix}docs/reports/UniFlow_KeHoach_PhanCong_NhiemVu.html" target="_blank" style="color: var(--text-muted); font-size: 0.7rem;">Report cũ ↗</a>
          <a href="https://github.com/MartialKingHcmus/UniFlow" target="_blank" style="color: var(--text-muted); font-size: 0.7rem;">GitHub Repo ↗</a>
        </div>
      </div>
    </aside>
    <div class="sidebar-backdrop" id="sidebar-backdrop"></div>
    """

def render_footer():
    return """
    <footer class="site-footer">
      <div class="footer-left">
        <span>UniFlow Developer Handbook · <strong>Baseline v3.1</strong> (27/11/2026)</span>
        <span style="color: var(--border-default)">|</span>
        <span>CSC13009 – Mobile Application Development · Group 08: TabToCode · Khoa CNTT - HCMUS</span>
      </div>
      <div class="footer-links">
        <a href="#top" title="Cuộn lên đầu trang">↑ Đầu trang</a>
      </div>
    </footer>
    """

def render_html_page(title, active_key, content_html, toc_items, is_member_page=False):
    base_prefix = "../" if is_member_page else ""
    topbar = render_topbar(is_member_page, title)
    sidebar = render_sidebar(active_key)
    footer = render_footer()
    
    toc_links = "\n".join([
        f'<li class="toc-item"><a href="#{item["id"]}" class="toc-link">{item["title"]}</a></li>'
        for item in toc_items
    ])
    
    return f"""<!DOCTYPE html>
<html lang="vi" data-theme="dark">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>{title} — UniFlow Developer Handbook</title>
  
  <!-- Design System CSS -->
  <link rel="stylesheet" href="{base_prefix}assets/css/tokens.css">
  <link rel="stylesheet" href="{base_prefix}assets/css/base.css">
  <link rel="stylesheet" href="{base_prefix}assets/css/layout.css">
  <link rel="stylesheet" href="{base_prefix}assets/css/components.css">
  <link rel="stylesheet" href="{base_prefix}assets/css/documentation.css">
  <link rel="stylesheet" href="{base_prefix}assets/css/responsive.css">

  <!-- Inter & JetBrains Mono Fonts -->
  <link rel="preconnect" href="https://fonts.googleapis.com">
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
  <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&family=JetBrains+Mono:wght@400;500;600&display=swap" rel="stylesheet">
</head>
<body id="top">
  <div class="app-wrapper">
    {topbar}

    <div class="main-layout">
      {sidebar}

      <main class="content-area">
        <div class="content-container">
          {content_html}
        </div>
      </main>

      <aside class="toc-sidebar">
        <div class="toc-title">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <line x1="8" y1="6" x2="21" y2="6"></line>
            <line x1="8" y1="12" x2="21" y2="12"></line>
            <line x1="8" y1="18" x2="21" y2="18"></line>
            <line x1="3" y1="6" x2="3.01" y2="6"></line>
            <line x1="3" y1="12" x2="3.01" y2="12"></line>
            <line x1="3" y1="18" x2="3.01" y2="18"></line>
          </svg>
          Mục lục trang
        </div>
        <ul class="toc-nav">
          {toc_links}
        </ul>
      </aside>
    </div>

    {footer}
  </div>

  <!-- Shared JavaScript Modules -->
  <script src="{base_prefix}assets/js/theme.js"></script>
  <script src="{base_prefix}assets/js/navigation.js"></script>
  <script src="{base_prefix}assets/js/search.js"></script>
  <script src="{base_prefix}assets/js/lightbox.js"></script>
  <script src="{base_prefix}assets/js/main.js"></script>

  <!-- Mermaid.js for Architecture & Flow Diagrams -->
  <script src="https://cdn.jsdelivr.net/npm/mermaid@10/dist/mermaid.min.js"></script>
  <script>
    if (window.mermaid) {
      const isDark = document.documentElement.getAttribute('data-theme') !== 'light';
      mermaid.initialize({
        startOnLoad: true,
        theme: isDark ? 'dark' : 'default',
        securityLevel: 'loose',
        fontFamily: 'Inter, sans-serif'
      });
    }
  </script>
</body>
</html>
"""

print("Helper renderers initialized.")
