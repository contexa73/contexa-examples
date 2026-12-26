(() => {
    const form = document.querySelector('form');

    function draw() {
        const text = TEXT[Lang.current];
        document.title = text.title;
        document.querySelectorAll('[data-t]').forEach(node => { node.textContent = text[node.dataset.t]; });
        document.querySelectorAll('[data-role]').forEach(node => { node.textContent = text.roles[node.dataset.role]; });
        document.querySelectorAll('[data-l]').forEach(node => node.setAttribute('aria-pressed', node.dataset.l === Lang.current));
        document.querySelectorAll('[data-u]').forEach(node => node.setAttribute('aria-pressed', node.dataset.u === form.username.value));
    }

    document.addEventListener('click', event => {
        const button = event.target.closest('button');
        if (button?.dataset.l) {
            Lang.set(button.dataset.l);
        } else if (button?.dataset.u) {
            form.username.value = button.dataset.u;
        }
        draw();
    });
    draw();
})();
