/**
 * UniFlow Navigation & Table of Contents (TOC) Scrollspy
 */

document.addEventListener('DOMContentLoaded', () => {
  // 1. Mobile Sidebar Drawer
  const mobileMenuBtn = document.getElementById('mobile-menu-btn');
  const sidebar = document.getElementById('sidebar');
  const backdrop = document.getElementById('sidebar-backdrop');

  function openSidebar() {
    sidebar?.classList.add('open');
    backdrop?.classList.add('active');
  }

  function closeSidebar() {
    sidebar?.classList.remove('open');
    backdrop?.classList.remove('active');
  }

  if (mobileMenuBtn) {
    mobileMenuBtn.addEventListener('click', () => {
      sidebar?.classList.contains('open') ? closeSidebar() : openSidebar();
    });
  }

  if (backdrop) {
    backdrop.addEventListener('click', closeSidebar);
  }

  // 2. Table of Contents Scrollspy
  const tocLinks = document.querySelectorAll('.toc-link');
  const observedSections = [];

  tocLinks.forEach(link => {
    const targetId = link.getAttribute('href')?.replace('#', '');
    if (targetId) {
      const el = document.getElementById(targetId);
      if (el) observedSections.push({ id: targetId, element: el, link: link });
    }
  });

  if (observedSections.length > 0 && 'IntersectionObserver' in window) {
    const observer = new IntersectionObserver((entries) => {
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          const id = entry.target.id;
          tocLinks.forEach(link => {
            if (link.getAttribute('href') === `#${id}`) {
              link.classList.add('active');
            } else {
              link.classList.remove('active');
            }
          });
        }
      });
    }, {
      rootMargin: '-80px 0px -70% 0px',
      threshold: 0
    });

    observedSections.forEach(sec => observer.observe(sec.element));
  }
});
