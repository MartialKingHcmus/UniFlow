"""
Generator for the 5 UniFlow Member Documentation Pages:
1. members/tv1-academic.html (TV1 - Võ Minh Khoa)
2. members/tv2-learning.html (TV2 - Nguyễn Quốc Nam)
3. members/tv3-project.html (TV3 - Huỳnh Vĩnh An)
4. members/tv4-performance.html (TV4 - Trương Lê Vũ Hoàng)
5. members/tv5-career.html (TV5 - Trần Tiến Đạt)
"""

import os
from build_docs_site import render_html_page, ROOT_DIR, MEMBERS_DIR

# Common builder for screen cards
def render_screen_card(screen_num, screen_name, priority, feature_ids, thumb_img, req_html, impl_html, states, flow_steps, checklist_items):
    features_str = " · ".join(feature_ids)
    prio_class = "badge-p0" if "P0" in priority else ("badge-p1" if "P1" in priority else "badge-p2")
    
    flow_steps_html = ""
    for idx, step in enumerate(flow_steps):
        flow_steps_html += f'<div class="flow-step-box">{step}</div>'
        if idx < len(flow_steps) - 1:
            flow_steps_html += '<div class="flow-step-arrow">➔</div>'
            
    checklist_html = ""
    for idx, item in enumerate(checklist_items):
        item_id = f"chk_s{screen_num.replace('.', '_')}_{idx}"
        checklist_html += f"""
        <div class="checklist-item">
          <input type="checkbox" id="{item_id}" class="checklist-checkbox">
          <label for="{item_id}" class="checklist-label">{item}</label>
        </div>
        """
        
    states_html = " ".join([f'<span class="state-chip">{s}</span>' for s in states])

    return f"""
    <div class="screen-spec-card" id="screen-{screen_num.replace('.', '-')}">
      <div class="screen-card-header">
        <div class="screen-title-area">
          <span class="badge {prio_class}">{priority}</span>
          <span class="screen-title">Screen {screen_num} – {screen_name}</span>
        </div>
        <div class="screen-features-list">
          Features: <strong>{features_str}</strong>
        </div>
      </div>

      <div class="screen-card-grid">
        <!-- Phone Mockup Frame Column -->
        <div class="phone-mockup-frame">
          <div class="phone-mockup-notch">
            <span>9:41</span>
            <div class="phone-notch-pill"></div>
            <span>📶 100%</span>
          </div>

          <div class="screen-thumb-wrapper" data-lightbox data-caption="Screen {screen_num} – {screen_name} (Android Mockup UI)">
            <img src="../uniflow-assets/{thumb_img}" alt="Screen {screen_num} - {screen_name}">
            <div class="zoom-overlay-hint">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="11" cy="11" r="8"></circle>
                <line x1="21" y1="21" x2="16.65" y2="16.65"></line>
                <line x1="11" y1="8" x2="11" y2="14"></line>
                <line x1="8" y1="11" x2="14" y2="11"></line>
              </svg>
              Xem ảnh gốc
            </div>
          </div>
          <div class="phone-mockup-label">Android UI Mockup · Reference Only</div>
        </div>

        <!-- Specifications Column -->
        <div class="screen-specs-col">
          <div>
            <div class="spec-block-title">Mục đích & Tình huống sử dụng</div>
            <p style="font-size: 0.875rem; margin-bottom: 0.75rem;">{req_html}</p>
          </div>

          <div>
            <div class="spec-block-title">Kỹ thuật & Data Source</div>
            <div style="font-size: 0.85rem; color: var(--text-secondary); line-height: 1.6;">
              {impl_html}
            </div>
          </div>

          <div>
            <div class="spec-block-title">Required UI States</div>
            <div class="states-badges-row">
              {states_html}
            </div>
          </div>
        </div>
      </div>

      <!-- Processing Flow -->
      <div class="processing-flow-card">
        <div class="spec-block-title">Processing Flow</div>
        <div class="flow-steps-row">
          {flow_steps_html}
        </div>
      </div>

      <!-- Acceptance Criteria Checklist -->
      <div style="margin-top: 1.5rem; padding-top: 1rem; border-top: 1px solid var(--border-subtle);">
        <div class="spec-block-title" style="display: flex; justify-content: space-between; align-items: center;">
          <span>Acceptance Criteria Checklist</span>
          <span style="font-size: 0.7rem; font-weight: normal; color: var(--text-muted); text-transform: none;">* Lưu trạng thái cục bộ tại trình duyệt</span>
        </div>
        <div class="checklist-group">
          {checklist_html}
        </div>
      </div>
    </div>
    """

print("Screen renderer module loaded.")
