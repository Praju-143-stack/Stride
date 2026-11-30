/**
 * Performant UI animations:
 * - IntersectionObserver scroll reveals (with optional stagger)
 * - Viewport-triggered number counter animations
 * - Viewport-triggered progress bar scaleX animations
 * - Subtle hero background scroll parallax
 * Respects prefers-reduced-motion accessibility settings.
 */

const REDUCED_MOTION = window.matchMedia?.("(prefers-reduced-motion: reduce)")?.matches ?? false;

export function initScrollReveals(root = document) {
    const targets = root.querySelectorAll("[data-reveal]:not(.is-revealed)");
    if (!targets.length) return;

    targets.forEach((el) => {
        if (el.dataset.revealDelay) {
            el.style.setProperty("--reveal-delay", `${el.dataset.revealDelay}ms`);
        }
    });

    if (REDUCED_MOTION || !("IntersectionObserver" in window)) {
        targets.forEach((el) => el.classList.add("is-revealed"));
        return;
    }

    const observer = new IntersectionObserver(
        (entries) => {
            entries.forEach((entry) => {
                if (entry.isIntersecting) {
                    entry.target.classList.add("is-revealed");
                    observer.unobserve(entry.target);
                }
            });
        },
        { threshold: 0.1, rootMargin: "0px 0px -24px 0px" }
    );

    targets.forEach((el) => observer.observe(el));
}

export function animateCounter(element, targetValue, { decimals = 0, suffix = "", durationMs = 950 } = {}) {
    if (!element) return;
    const numericTarget = Number(targetValue);
    if (!Number.isFinite(numericTarget)) {
        element.textContent = `${targetValue}${suffix}`;
        return;
    }

    const format = (val) => `${val.toLocaleString(undefined, {
        minimumFractionDigits: decimals,
        maximumFractionDigits: decimals
    })}${suffix}`;

    if (REDUCED_MOTION) {
        element.textContent = format(numericTarget);
        return;
    }

    const run = () => {
        const startTime = performance.now();
        const step = (now) => {
            const elapsed = Math.min(1, (now - startTime) / durationMs);
            const eased = 1 - Math.pow(1 - elapsed, 3);
            element.textContent = format(numericTarget * eased);
            if (elapsed < 1) {
                window.requestAnimationFrame(step);
            }
        };
        window.requestAnimationFrame(step);
    };

    if (!("IntersectionObserver" in window)) {
        run();
        return;
    }

    const observer = new IntersectionObserver(
        (entries) => {
            if (entries[0]?.isIntersecting) {
                observer.disconnect();
                run();
            }
        },
        { threshold: 0.25 }
    );
    observer.observe(element);
}

export function initProgressBars(root = document) {
    const bars = root.querySelectorAll("[data-progress]");
    if (!bars.length) return;

    const activate = (bar) => {
        const pct = Math.min(100, Math.max(0, Number(bar.dataset.progress || 0)));
        bar.style.transform = `scaleX(${pct / 100})`;
    };

    if (REDUCED_MOTION || !("IntersectionObserver" in window)) {
        bars.forEach(activate);
        return;
    }

    const observer = new IntersectionObserver(
        (entries) => {
            entries.forEach((entry) => {
                if (entry.isIntersecting) {
                    activate(entry.target);
                    observer.unobserve(entry.target);
                }
            });
        },
        { threshold: 0.2 }
    );
    bars.forEach((bar) => observer.observe(bar));
}

export function initHeroParallax(bgElement) {
    if (!bgElement || REDUCED_MOTION) return;

    let ticking = false;
    window.addEventListener("scroll", () => {
        if (ticking || window.scrollY > 750) return;
        ticking = true;
        window.requestAnimationFrame(() => {
            const offset = Math.min(window.scrollY * 0.16, 70);
            bgElement.style.transform = `scale(1.04) translate3d(0, ${offset}px, 0)`;
            ticking = false;
        });
    }, { passive: true });
}
