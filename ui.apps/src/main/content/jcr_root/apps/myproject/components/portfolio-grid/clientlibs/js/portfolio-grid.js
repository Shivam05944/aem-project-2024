(function () {
  "use strict";

  const SELECTOR = '[data-cmp-is="portfolio-grid"]';

  function initPortfolioGrid(root) {
    if (root.dataset.initialized === "true") return;
    root.dataset.initialized = "true";

    const buttons = root.querySelectorAll(".cmp-portfolio__filter-btn");
    const cards = root.querySelectorAll(".cmp-portfolio__card");

    buttons.forEach((btn) => {
      btn.addEventListener("click", () => {
        const selected = btn.dataset.filter;

        buttons.forEach((b) => {
          const active = b === btn;
          b.classList.toggle("is-active", active);
          b.setAttribute("aria-selected", String(active));
        });

        cards.forEach((card) => {
          const match = selected === "all" || card.dataset.category === selected;
          card.classList.toggle("is-hidden", !match);
        });

        window.adobeDataLayer = window.adobeDataLayer || [];
        window.adobeDataLayer.push({
          event: "portfolioFilterClick",
          component: {
            id: root.id,
            filterSelected: selected
          }
        });
      });
    });
  }

  document.addEventListener("DOMContentLoaded", () => {
    document.querySelectorAll(SELECTOR).forEach(initPortfolioGrid);
  });
})();