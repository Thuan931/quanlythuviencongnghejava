(() => {
    const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const revealTargets = document.querySelectorAll(
        'main > section, main .page-intro, main .surface, main .admin-card, main .metric-card, main .book-card, main .category-tile, main .promise-item, main .admin-stat-card, main .timeline-item, main .auth-card, main .reader-book, main .qr-card'
    );

    if (!reducedMotion && revealTargets.length) {
        document.body.classList.add('motion-ready');
        revealTargets.forEach((element, index) => {
            element.setAttribute('data-reveal', '');
            element.style.setProperty('--reveal-delay', `${Math.min(index % 6, 5) * 65}ms`);
        });

        if ('IntersectionObserver' in window) {
            const observer = new IntersectionObserver((entries, currentObserver) => {
                entries.forEach((entry) => {
                    if (entry.isIntersecting) {
                        entry.target.classList.add('is-visible');
                        currentObserver.unobserve(entry.target);
                    }
                });
            }, { threshold: 0.12, rootMargin: '0px 0px -35px 0px' });
            revealTargets.forEach((element) => observer.observe(element));
        } else {
            revealTargets.forEach((element) => element.classList.add('is-visible'));
        }
    }

    const countTargets = document.querySelectorAll('[data-count-up]');
    const animateCount = (element) => {
        const target = Number(element.dataset.countUp);
        if (reducedMotion || !Number.isFinite(target)) return;
        const start = performance.now();
        const duration = 850;
        const format = new Intl.NumberFormat('vi-VN');
        const tick = (now) => {
            const progress = Math.min((now - start) / duration, 1);
            const eased = 1 - Math.pow(1 - progress, 3);
            element.textContent = format.format(Math.round(target * eased));
            if (progress < 1) requestAnimationFrame(tick);
        };
        requestAnimationFrame(tick);
    };
    if ('IntersectionObserver' in window) {
        const countObserver = new IntersectionObserver((entries, observer) => {
            entries.forEach((entry) => {
                if (!entry.isIntersecting) return;
                animateCount(entry.target);
                observer.unobserve(entry.target);
            });
        }, { threshold: .45 });
        countTargets.forEach((element) => countObserver.observe(element));
    } else {
        countTargets.forEach(animateCount);
    }
})();

(() => {
    if (document.body.dataset.loggedIn !== 'true') return;

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const socket = new WebSocket(`${protocol}//${window.location.host}/ws/thong-bao`);
    const host = document.getElementById('notification-toasts');

    socket.addEventListener('message', ({ data }) => {
        let notification;
        try {
            notification = JSON.parse(data);
        } catch {
            return;
        }
        if (notification.type !== 'NOTIFICATION' || !host) return;

        const toast = document.createElement('div');
        toast.className = 'toast align-items-center border-0 text-bg-dark';
        toast.setAttribute('role', 'status');
        toast.setAttribute('aria-live', 'polite');
        const body = document.createElement('div');
        body.className = 'd-flex';
        const content = document.createElement('div');
        content.className = 'toast-body';
        const title = document.createElement('strong');
        title.className = 'd-block mb-1';
        title.textContent = notification.title || 'BookNest';
        const message = document.createElement('span');
        message.textContent = notification.message || '';
        content.append(title, message);
        const close = document.createElement('button');
        close.type = 'button';
        close.className = 'btn-close btn-close-white me-2 m-auto';
        close.setAttribute('data-bs-dismiss', 'toast');
        close.setAttribute('aria-label', 'Đóng');
        body.append(content, close);
        toast.append(body);

        if (notification.link) {
            const link = document.createElement('a');
            link.className = 'stretched-link';
            link.href = notification.link;
            link.setAttribute('aria-label', 'Mở thông báo');
            toast.querySelector('.toast-body').append(link);
        }
        host.append(toast);
        bootstrap.Toast.getOrCreateInstance(toast, { delay: 6500 }).show();
        const notificationLink = document.querySelector('.nav-icon-link[aria-label="Thông báo"]');
        if (notificationLink) {
            let badge = notificationLink.querySelector('.nav-count');
            if (!badge) {
                badge = document.createElement('span');
                badge.className = 'nav-count';
                notificationLink.append(badge);
            }
            badge.textContent = String(Number(badge.textContent || 0) + 1);
        }
    });
})();

(() => {
    const cart = document.querySelector('[data-cart-totals-url]');
    if (cart) {
        const days = document.getElementById('days');
        const shipping = document.getElementById('shipping');
        const cod = document.getElementById('cod');
        const checkout = cart.querySelector('a[href*="/thanh-toan"]');
        const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 });
        let requestId = 0;
        const refresh = async () => {
            const currentRequest = ++requestId;
            const url = new URL(cart.dataset.cartTotalsUrl, window.location.origin);
            url.searchParams.set('days', days?.value || '14');
            url.searchParams.set('shipping', shipping?.value || 'STANDARD');
            url.searchParams.set('cod', cod?.checked ? 'true' : 'false');
            try {
                const response = await fetch(url, { headers: { Accept: 'application/json' } });
                if (!response.ok) return;
                const totals = await response.json();
                if (currentRequest !== requestId) return;
                const setMoney = (id, value) => {
                    const element = document.getElementById(id);
                    if (element && Number.isFinite(Number(value))) element.textContent = money.format(Number(value));
                };
                setMoney('cart-rental', totals.rentalFee);
                setMoney('cart-deposit', totals.deposit);
                setMoney('cart-shipping', totals.shippingFee);
                setMoney('cart-total', totals.total);
                const walletNote = document.getElementById('wallet-note');
                if (walletNote) walletNote.textContent = totals.duSoDu ? 'Số dư ví đủ thanh toán.' : 'Bạn có thể nạp thêm tiền vào Ví BookNest.';
                if (checkout) {
                    const checkoutUrl = new URL(checkout.href);
                    checkoutUrl.searchParams.set('days', days?.value || '14');
                    checkoutUrl.searchParams.set('shipping', shipping?.value || 'STANDARD');
                    checkoutUrl.searchParams.set('cod', cod?.checked ? 'true' : 'false');
                    checkout.href = checkoutUrl.toString();
                }
            } catch {
                // Keep the server-rendered estimate visible if the totals endpoint is unavailable.
            }
        };
        [days, shipping, cod].forEach((control) => control?.addEventListener('change', refresh));

        document.querySelectorAll('form[action*="/gio-hang/cap-nhat"] input[name="soLuong"]').forEach((input) => {
            input.addEventListener('change', () => {
                if (input.form && input.value !== '') input.form.requestSubmit();
            });
        });
    }
})();

(() => {
    const checkout = document.querySelector('[data-checkout-shipping]');
    const checkbox = document.getElementById('codPayment');
    const totalElement = document.getElementById('checkout-online-total');
    const note = document.querySelector('[data-cod-note]');
    if (!checkout || !checkbox || !totalElement) return;
    const total = Number(totalElement.dataset.checkoutTotal || 0);
    const shipping = Number(checkout.dataset.checkoutShipping || 0);
    const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 });
    const update = () => {
        totalElement.textContent = money.format(Math.max(0, total - (checkbox.checked ? shipping : 0)));
        if (note) note.hidden = !checkbox.checked;
    };
    checkbox.addEventListener('change', update);
    update();
})();

(() => {
    const root = document.querySelector('[data-reader]');
    if (!root) return;
    const bookId = root.dataset.reader;
    const total = Math.max(1, Number(root.dataset.totalPages || 1));
    const previewLimit = Math.max(1, Number(root.dataset.previewLimit || 3));
    const canRead = root.dataset.canRead === 'true';
    const input = document.getElementById('readerPageInput');
    const progress = document.getElementById('readerProgress');
    const progressLabel = document.getElementById('readerProgressLabel');
    const bookElement = document.getElementById('readerBook');
    const flipHost = document.getElementById('readerFlip');
    if (!bookElement || !flipHost) return;

    let current = Math.min(total, Math.max(1, Number(root.dataset.currentPage || 1)));
    const pages = [];
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content || '';
    const pageUrl = (page) => {
        const base = canRead ? `/ebook/doc/${bookId}/trang/` : `/ebook/xem-thu/${bookId}/trang/`;
        return `${base}${page}.png`;
    };
    const gateMarkup = () => `
        <div class="reader-gate">
            <div class="reader-gate-card">
                <span class="reader-gate-mark" aria-hidden="true"></span>
                <p class="section-kicker mt-3">ĐỌC THỬ ĐÃ KẾT THÚC</p>
                <h2 class="surface-title">Mở trọn cuốn sách</h2>
                <p class="section-description">Mua Ebook để đọc toàn bộ ${total} trang và lưu tiến độ.</p>
                <form action="/ebook/mua/${bookId}" method="post" class="vstack gap-2" data-confirm="Bạn xác nhận mua Ebook này?">
                    <input type="hidden" name="_csrf" value="${csrfToken}">
                    <select class="form-select" name="phuongThuc">
                        <option value="WALLET">Ví BookNest</option>
                        <option value="BANK_TRANSFER">Chuyển khoản QR</option>
                        <option value="VNPAY">VNPay Sandbox</option>
                    </select>
                    <button class="btn btn-terracotta rounded-pill" type="submit">Mua Ebook</button>
                </form>
            </div>
        </div>`;

    for (let page = 1; page <= total; page += 1) {
        const element = document.createElement('div');
        element.className = 'reader-flip-page';
        element.dataset.page = String(page);
        flipHost.append(element);
        pages.push(element);
    }

    const ensurePage = (page) => {
        if (page < 1 || page > total) return;
        const element = pages[page - 1];
        if (!element || element.dataset.ready === 'true') return;
        element.dataset.ready = 'true';
        if (!canRead && page > previewLimit) {
            element.classList.add('is-gated');
            element.innerHTML = gateMarkup();
            return;
        }
        const image = new Image();
        image.onload = () => {
            element.style.backgroundImage = `url("${image.src}")`;
        };
        image.src = pageUrl(page);
    };
    const ensureView = () => {
        let view = [current];
        try {
            view = window.jQuery(flipHost).turn('view');
        } catch {
            // Fall back to the current page when turn.js is not ready yet.
        }
        view.filter((page) => page > 0).forEach((page) => {
            ensurePage(page);
            ensurePage(page + 1);
        });
    };
    const updateUi = () => {
        if (input) input.value = String(current);
        if (progress) progress.style.width = `${Math.min(100, current / total * 100)}%`;
        if (progressLabel) progressLabel.textContent = String(current);
        const previous = root.querySelector('[data-reader-prev]');
        const next = root.querySelector('[data-reader-next]');
        if (previous) previous.disabled = current <= 1;
        if (next) next.disabled = current >= total;
    };
    const saveProgress = async (page) => {
        if (!canRead) return;
        const header = document.querySelector('meta[name="_csrf_header"]')?.content;
        if (!csrfToken || !header) return;
        try {
            await fetch(`/ebook/doc/${bookId}/tien-do?page=${page}`, { method: 'POST', headers: { [header]: csrfToken } });
        } catch {
            // Reading stays available if saving progress is temporarily interrupted.
        }
    };
    const goTo = (page) => {
        if (!window.jQuery || !window.jQuery.fn.turn) return;
        window.jQuery(flipHost).turn('page', Math.min(total, Math.max(1, Math.floor(Number(page) || 1))));
    };

    ensurePage(current);
    ensurePage(current + 1);

    if (window.jQuery && window.jQuery.fn.turn) {
        const available = Math.max(320, bookElement.clientWidth - 36);
        const single = window.innerWidth < 768 || total < 2;
        const pageWidth = single ? available : Math.floor(available / 2);
        window.jQuery(flipHost).turn({
            width: single ? pageWidth : available,
            height: Math.round(pageWidth * 1.42),
            display: single ? 'single' : 'double',
            duration: 700,
            gradients: true,
            acceleration: true,
            elevation: 40,
            page: current,
            when: {
                turning: (event, page) => {
                    ensurePage(page);
                    ensurePage(page + 1);
                    ensurePage(page + 2);
                },
                turned: (event, page) => {
                    current = page;
                    ensureView();
                    updateUi();
                    saveProgress(page);
                }
            }
        });
        ensureView();
        updateUi();
        saveProgress(current);
    }

    root.querySelector('[data-reader-prev]')?.addEventListener('click', () => {
        if (window.jQuery) window.jQuery(flipHost).turn('previous');
    });
    root.querySelector('[data-reader-next]')?.addEventListener('click', () => {
        if (window.jQuery) window.jQuery(flipHost).turn('next');
    });
    input?.addEventListener('change', () => goTo(input.value));
    input?.addEventListener('keydown', (event) => {
        if (event.key === 'Enter') {
            event.preventDefault();
            goTo(input.value);
        }
    });
    window.addEventListener('keydown', (event) => {
        if (event.target instanceof HTMLInputElement || event.target instanceof HTMLTextAreaElement) return;
        if (event.key === 'ArrowLeft') {
            event.preventDefault();
            window.jQuery?.(flipHost).turn('previous');
        } else if (event.key === 'ArrowRight') {
            event.preventDefault();
            window.jQuery?.(flipHost).turn('next');
        }
    });
})();

(() => {
    document.querySelectorAll('[data-fill-login]').forEach((button) => button.addEventListener('click', () => {
        const email = document.getElementById('loginEmail');
        const password = document.getElementById('loginPassword');
        if (email) email.value = button.dataset.email || '';
        if (password) password.value = button.dataset.password || '';
        email?.focus();
    }));

    document.addEventListener('submit', (event) => {
        const form = event.target;
        if (form instanceof HTMLFormElement && form.matches('form[data-confirm]')
                && !window.confirm(form.dataset.confirm || 'Bạn có chắc muốn tiếp tục?')) {
            event.preventDefault();
        }
    });

    document.querySelectorAll('[data-auto-print]').forEach((page) => {
        if (page.dataset.autoPrint === 'false') return;
        window.setTimeout(() => window.print(), 350);
    });

    const audience = document.querySelector('[data-audience-select]');
    const emailField = document.querySelector('[data-audience-email]');
    const syncAudience = () => {
        if (!audience || !emailField) return;
        const isEmail = audience.value === 'EMAIL';
        emailField.hidden = !isEmail;
        const input = emailField.querySelector('input');
        if (input) input.required = isEmail;
    };
    audience?.addEventListener('change', syncAudience);
    syncAudience();
    const previewTitle = document.getElementById('noticePreviewTitle');
    const previewBody = document.getElementById('noticePreviewBody');
    const noticeTitle = document.getElementById('noticeTitle');
    const noticeBody = document.getElementById('noticeBody');
    const syncPreview = () => {
        if (previewTitle) previewTitle.textContent = noticeTitle?.value.trim() || 'Tiêu đề thông báo';
        if (previewBody) previewBody.textContent = noticeBody?.value.trim() || 'Bản xem trước nội dung sẽ hiển thị tại đây.';
    };
    noticeTitle?.addEventListener('input', syncPreview);
    noticeBody?.addEventListener('input', syncPreview);
    syncPreview();
})();

(() => {
    const draw = (id, data, colors) => {
        const canvas = document.getElementById(id);
        if (!canvas || !window.Chart || !data || !Array.isArray(data.labels) || !Array.isArray(data.values)) return;
        new Chart(canvas, {
            type: 'line',
            data: { labels: data.labels, datasets: [{ data: data.values, borderColor: colors.line, backgroundColor: colors.fill, fill: true, tension: .36, borderWidth: 2, pointRadius: 3, pointHoverRadius: 6, pointBackgroundColor: '#fff', pointBorderWidth: 2 }] },
            options: { maintainAspectRatio: false, animation: { duration: 850, easing: 'easeOutQuart' }, plugins: { legend: { display: false }, tooltip: { displayColors: false, callbacks: { label: (context) => new Intl.NumberFormat('vi-VN').format(context.parsed.y) + ' ₫' } } }, scales: { x: { grid: { display: false }, ticks: { color: '#858a81', maxRotation: 0, autoSkip: true } }, y: { beginAtZero: true, grid: { color: 'rgba(49,76,59,.08)' }, ticks: { color: '#858a81', callback: (value) => new Intl.NumberFormat('vi-VN', { notation: 'compact' }).format(value) } } } }
        });
    };
    draw('revenueChart', window.bookNestRevenue, { line: '#314c3b', fill: 'rgba(49,76,59,.10)' });
    draw('dailyRevenueChart', window.bookNestDaily, { line: '#bd634d', fill: 'rgba(189,99,77,.12)' });
})();
