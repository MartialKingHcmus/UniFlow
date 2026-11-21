# -*- coding: utf-8 -*-

FOOTER_JS = """
        <!-- Footer -->
        <footer>
            <div style="font-weight: 700; font-size: 15px; color: var(--dark); margin-bottom: 6px;">UniFlow – Smart Student Planner & Project Collaboration</div>
            <p style="margin-bottom: 12px;">Đồ án môn học Lập trình Thiết bị Di động (Mobile Software Development) – Nhóm 5 thành viên</p>
            <div style="display: flex; justify-content: center; gap: 16px; font-size: 12px; color: var(--text-muted); flex-wrap: wrap;">
                <span>Android: Kotlin & Jetpack Compose</span>
                <span>•</span>
                <span>Backend: Node.js, Express & Firebase</span>
                <span>•</span>
                <span>AI: Google Gemini API & ML Kit</span>
                <span>•</span>
                <span>Payment: SePay & VietQR</span>
            </div>
            <p style="margin-top: 16px; font-size: 11px; color: #94a3b8;">Tài liệu đặc tả kiến trúc và kế hoạch triển khai song song – Được tạo tự động cho nhóm phát triển UniFlow</p>
        </footer>

    </div><!-- End .container -->

    <!-- Interactive Script -->
    <script>
        // Live Filter Function
        function filterContent() {
            const input = document.getElementById('taskSearchInput').value.toLowerCase().trim();
            const cards = document.querySelectorAll('.screen-card, .ai-card, tr');

            cards.forEach(card => {
                if (card.tagName === 'TR' && card.parentElement.tagName === 'THEAD') return;
                const text = card.textContent.toLowerCase();
                if (!input || text.includes(input)) {
                    card.style.display = '';
                } else {
                    card.style.display = 'none';
                }
            });
        }

        // Active Navigation on Scroll
        window.addEventListener('scroll', () => {
            const sections = document.querySelectorAll('.section, .member-block[id], .hero[id]');
            const navLinks = document.querySelectorAll('.nav-link');
            let current = '';

            sections.forEach(section => {
                const sectionTop = section.offsetTop - 120;
                if (window.scrollY >= sectionTop) {
                    current = section.getAttribute('id');
                }
            });

            navLinks.forEach(link => {
                link.classList.remove('active');
                if (link.getAttribute('href') === '#' + current) {
                    link.classList.add('active');
                }
            });
        });

        // Automatic card expand before print
        window.onbeforeprint = () => {
            document.querySelectorAll('.screen-card, .ai-card, tr').forEach(el => {
                el.style.display = '';
            });
        };
    </script>
</body>
</html>
"""
