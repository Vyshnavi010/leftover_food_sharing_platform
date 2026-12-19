/**
 * Left Over Food Sharing Platform — Frontend Interactivity
 * Features: Sidebar toggle, dropdowns, live notification polling,
 *           pickup deadline countdown timers, confirmation dialogs,
 *           loading indicators, and client-side table search.
 */

(function () {
    'use strict';

    // 1. Mobile sidebar toggle
    const sidebar = document.getElementById('sidebar');
    const menuToggle = document.getElementById('menuToggle');
    if (menuToggle && sidebar) {
        menuToggle.addEventListener('click', () => sidebar.classList.toggle('open'));
        document.addEventListener('click', (e) => {
            if (window.innerWidth <= 820 && sidebar.classList.contains('open')) {
                if (!sidebar.contains(e.target) && !menuToggle.contains(e.target)) {
                    sidebar.classList.remove('open');
                }
            }
        });
    }

    // 2. Dropdown menus (notification bell & profile)
    document.querySelectorAll('[data-dropdown-toggle]').forEach((btn) => {
        btn.addEventListener('click', (e) => {
            e.stopPropagation();
            const parent = btn.closest('.dropdown');
            document.querySelectorAll('.dropdown.open').forEach((d) => {
                if (d !== parent) d.classList.remove('open');
            });
            parent.classList.toggle('open');
        });
    });

    document.addEventListener('click', () => {
        document.querySelectorAll('.dropdown.open').forEach((d) => d.classList.remove('open'));
    });

    // 3. Confirmation dialogs on forms/buttons with data-confirm
    document.addEventListener('submit', (e) => {
        const form = e.target;
        const msg = form.getAttribute('data-confirm');
        if (msg && !window.confirm(msg)) {
            e.preventDefault();
            return;
        }
        if (form.hasAttribute('data-loading')) {
            showLoader();
        }
    });

    // 4. Auto-dismiss flash alerts after 7 seconds
    document.querySelectorAll('.alert[data-autodismiss]').forEach((el) => {
        setTimeout(() => {
            el.style.transition = 'opacity 0.4s ease';
            el.style.opacity = '0';
            setTimeout(() => el.remove(), 400);
        }, 7000);
    });

    // 5. Pickup deadline live countdown timers
    function updateCountdowns() {
        const now = Date.now();
        document.querySelectorAll('[data-deadline]').forEach((el) => {
            const iso = el.getAttribute('data-deadline');
            if (!iso) return;
            const target = new Date(iso).getTime();
            if (isNaN(target)) return;

            const diffMs = target - now;
            if (diffMs <= 0) {
                el.textContent = 'Deadline Passed';
                el.classList.add('urgent');
                return;
            }
            const totalMin = Math.floor(diffMs / 60000);
            const hrs = Math.floor(totalMin / 60);
            const mins = totalMin % 60;
            const days = Math.floor(hrs / 24);

            if (days > 0) {
                el.textContent = `${days}d ${hrs % 24}h left`;
                el.classList.remove('urgent');
            } else {
                el.textContent = `${hrs}h ${mins}m left`;
                if (hrs < 2) el.classList.add('urgent');
                else el.classList.remove('urgent');
            }
        });
    }
    if (document.querySelector('[data-deadline]')) {
        updateCountdowns();
        setInterval(updateCountdowns, 30000);
    }

    // 6. Real-time notification polling (every 20 seconds when authenticated)
    const badgeEl = document.getElementById('notifCountBadge');
    const dropdownListEl = document.getElementById('notifDropdownList');

    function pollNotifications() {
        if (!badgeEl) return;
        fetch('/api/notifications/unread', { credentials: 'same-origin' })
            .then((r) => (r.ok ? r.json() : null))
            .then((data) => {
                if (!data) return;
                if (data.count > 0) {
                    badgeEl.textContent = data.count > 99 ? '99+' : data.count;
                    badgeEl.style.display = 'inline-flex';
                } else {
                    badgeEl.style.display = 'none';
                }
                if (dropdownListEl && Array.isArray(data.items)) {
                    if (data.items.length === 0) {
                        dropdownListEl.innerHTML = '<div class="dropdown-item" style="color:#7B9286;">No notifications yet.</div>';
                    } else {
                        dropdownListEl.innerHTML = data.items.slice(0, 5).map((n) => `
                            <a href="${escapeAttr(n.linkUrl || '/notifications')}" class="dropdown-item" style="${n.read ? 'opacity:0.72;' : 'background:#F4FBF6;'}">
                                <div class="notif-item-title">${escapeHtml(n.title)}</div>
                                <div class="notif-item-msg">${escapeHtml(n.message)}</div>
                            </a>
                        `).join('');
                    }
                }
            })
            .catch(() => { /* ignore silent network errors */ });
    }

    if (badgeEl) {
        setInterval(pollNotifications, 20000);
    }

    // 7. Live donation status polling on tracking page
    const trackContainer = document.querySelector('[data-track-donation-id]');
    if (trackContainer) {
        const donationId = trackContainer.getAttribute('data-track-donation-id');
        let lastStatus = trackContainer.getAttribute('data-track-status');
        setInterval(() => {
            fetch(`/api/donations/${encodeURIComponent(donationId)}/status`, { credentials: 'same-origin' })
                .then((r) => (r.ok ? r.json() : null))
                .then((data) => {
                    if (data && data.status && data.status !== lastStatus) {
                        lastStatus = data.status;
                        window.location.reload();
                    }
                })
                .catch(() => {});
        }, 15000);
    }

    // 8. Client-side table filter helper
    document.querySelectorAll('[data-table-filter]').forEach((input) => {
        const targetSelector = input.getAttribute('data-table-filter');
        const table = document.querySelector(targetSelector);
        if (!table) return;
        input.addEventListener('input', () => {
            const term = input.value.trim().toLowerCase();
            table.querySelectorAll('tbody tr').forEach((row) => {
                const text = row.textContent.toLowerCase();
                row.style.display = text.includes(term) ? '' : 'none';
            });
        });
    });

    function showLoader() {
        const loader = document.getElementById('loadingOverlay');
        if (loader) loader.classList.add('show');
    }

    function escapeHtml(str) {
        const div = document.createElement('div');
        div.textContent = str == null ? '' : String(str);
        return div.innerHTML;
    }

    function escapeAttr(str) {
        return escapeHtml(str).replace(/"/g, '&quot;');
    }
})();
