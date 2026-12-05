(function() {
    var skipSelectors = [
        '[class*="skip"]',
        '[class*="close-ad"]',
        '[id*="close-ad"]'
    ];
    skipSelectors.forEach(function(sel) {
        var el = document.querySelector(sel);
        if (el) el.click();
    });

    var playSelectors = [
        '.vjs-big-play-button',
        '.jw-icon-display',
        '.dplayer-play-icon',
        '.art-state',
        '[class*="play-btn"]',
        'button[aria-label*="Play"]'
    ];
    playSelectors.forEach(function(sel) {
        var btn = document.querySelector(sel);
        if (btn) btn.click();
    });

    var videos = document.querySelectorAll('video');
    videos.forEach(function(v) {
        v.muted = false;
        var p = v.play();
        if (p && p.catch) p.catch(function() {});
    });
})();
