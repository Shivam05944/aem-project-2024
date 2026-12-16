(function () {
  "use strict";

  function initSearch(root) {
    if (root.dataset.initialized === "true") return;
    root.dataset.initialized = "true";

    const endpoint = root.dataset.endpoint;
    const limit = parseInt(root.dataset.limit, 10) || 6;
    const input = root.querySelector(".cmp-search__input");
    const btn = root.querySelector(".cmp-search__btn");
    const statusEl = root.querySelector(".cmp-search__status");
    const resultsEl = root.querySelector(".cmp-search__results");
    const paginationEl = root.querySelector(".cmp-search__pagination");
    const prevBtn = root.querySelector(".cmp-search__prev");
    const nextBtn = root.querySelector(".cmp-search__next");

    let currentQuery = "";
    let currentOffset = 0;
    let debounceTimer = null;

    async function runSearch(query, offset) {
      if (!query || query.trim().length < 2) {
        statusEl.textContent = "Enter at least 2 characters to search.";
        resultsEl.innerHTML = "";
        paginationEl.hidden = true;
        return;
      }

      statusEl.textContent = "Searching...";
      try {
        const url = `${endpoint}?q=${encodeURIComponent(query.trim())}&offset=${offset}&limit=${limit}`;
        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const data = await res.json();

        currentQuery = query.trim();
        currentOffset = data.offset;
        renderResults(data);
      } catch (err) {
        statusEl.textContent = "Search is temporarily unavailable.";
        resultsEl.innerHTML = "";
        paginationEl.hidden = true;
      }
    }

    function renderResults(data) {
      resultsEl.innerHTML = "";
      if (!data.results || data.results.length === 0) {
        statusEl.textContent = `No results found for "${currentQuery}".`;
        paginationEl.hidden = true;
        return;
      }

      statusEl.textContent = `Showing ${data.offset + 1}–${data.offset + data.results.length} results`;

      data.results.forEach((item) => {
        const article = document.createElement("article");
        article.className = "cmp-search__item";

        const h3 = document.createElement("h3");
        h3.className = "cmp-search__item-title";
        const a = document.createElement("a");
        a.href = item.path;
        a.textContent = item.title;
        h3.appendChild(a);

        const p = document.createElement("p");
        p.className = "cmp-search__item-desc";
        p.textContent = item.description || "";

        article.appendChild(h3);
        article.appendChild(p);

        if (item.lastModified) {
          const span = document.createElement("span");
          span.className = "cmp-search__item-date";
          span.textContent = `Updated: ${item.lastModified}`;
          article.appendChild(span);
        }
        resultsEl.appendChild(article);
      });

      paginationEl.hidden = !(data.offset > 0 || data.hasMore);
      prevBtn.disabled = data.offset <= 0;
      nextBtn.disabled = !data.hasMore;
    }

    input.addEventListener("input", () => {
      clearTimeout(debounceTimer);
      debounceTimer = setTimeout(() => runSearch(input.value, 0), 350);
    });

    btn.addEventListener("click", () => runSearch(input.value, 0));
    prevBtn.addEventListener("click", () => runSearch(currentQuery, Math.max(0, currentOffset - limit)));
    nextBtn.addEventListener("click", () => runSearch(currentQuery, currentOffset + limit));
  }

  document.addEventListener("DOMContentLoaded", () => {
    document.querySelectorAll('[data-cmp-is="site-search"]').forEach(initSearch);
  });
})();