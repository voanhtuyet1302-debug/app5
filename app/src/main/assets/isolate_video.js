(function() {
    var style = document.createElement('style');
    style.innerHTML = [
        'header, footer, nav, aside,',
        '[class*="chat"], [id*="chat"], .box-chat,',
        '[class*="comment"], [id*="comment"],',
        '[class*="banner"], [class*="ads"], [id*="ads"], [class*="popup"], [class*="modal"] {',
        '  display: none !important; width: 0 !important; height: 0 !important; opacity: 0 !important; pointer-events: none !important;',
        '}',
        'html, body {',
        '  margin: 0 !important; padding: 0 !important; background: #000 !important; overflow: hidden !important;',
        '}'
    ].join('\n');
    document.head.appendChild(style);

    var target = document.querySelector(
        'video, iframe[src*="player"], iframe[src*="live"], iframe[src*="embed"], iframe[src*="stream"], .player-container iframe, .box-video iframe, #player'
    );
    if (target) {
        document.body.innerHTML = '';
        target.style.position = 'fixed';
        target.style.top = '0';
        target.style.left = '0';
        target.style.width = '100vw';
        target.style.height = '100vh';
        target.style.zIndex = '999999';
        target.style.border = 'none';
        target.style.background = '#000';
        document.body.appendChild(target);
    }
})();
