(function() {
    function toAbsUrl(raw) {
        if (!raw) return '';
        var s = String(raw).trim();
        if (!s || s.indexOf('data:image/gif') === 0 || s.indexOf('data:image/svg+xml;base64,PHN2Zy') === 0) return '';
        try {
            return new URL(s, window.location.href).href;
        } catch (e) {
            return '';
        }
    }

    function resolveImgUrl(el) {
        if (!el) return '';
        if (el.tagName === 'IMG') {
            var attrs = ['data-src', 'data-lazy-src', 'data-original', 'data-url', 'src'];
            for (var i = 0; i < attrs.length; i++) {
                var val = el.getAttribute(attrs[i]);
                if (val && val.indexOf('data:image') !== 0) {
                    var u = toAbsUrl(val);
                    if (u) return u;
                }
            }
            if (el.currentSrc && el.currentSrc.indexOf('data:image') !== 0) {
                return toAbsUrl(el.currentSrc);
            }
            var srcset = el.getAttribute('srcset') || el.getAttribute('data-srcset') || '';
            if (srcset) {
                var first = srcset.split(',')[0].trim().split(/\s+/)[0];
                var u2 = toAbsUrl(first);
                if (u2) return u2;
            }
        }
        var bg = window.getComputedStyle(el).backgroundImage || '';
        var m = bg.match(/url\(["']?([^"')]+)["']?\)/i);
        if (m && m[1] && m[1].indexOf('data:image') !== 0) {
            return toAbsUrl(m[1]);
        }
        return '';
    }

    var allImgs = document.querySelectorAll('img');
    for (var k = 0; k < allImgs.length; k++) {
        var im = allImgs[k];
        var realSrc = im.getAttribute('data-src') || im.getAttribute('data-lazy-src') || im.getAttribute('data-original');
        if (realSrc && (!im.src || im.src.indexOf('data:') === 0)) {
            im.src = realSrc;
        }
    }

    var host = window.location.hostname.replace(/^www\./, '');
    var badLinkRe = /(8xbet|bet88|fun88|fb88|w88|m88|kubet|nha-cai|khuyen-mai|casino|telegram|t\.me|facebook|zalo)/i;
    var timeDateRe = /\b\d{1,2}:\d{2}\s*-\s*\d{1,2}[.\/-]\d{1,2}\b/g;
    var simpleTimeRe = /\b\d{1,2}:\d{2}\b/g;

    function countTimestamps(text) {
        var m1 = text.match(timeDateRe);
        if (m1 && m1.length > 0) return m1.length;
        var m2 = text.match(simpleTimeRe);
        return m2 ? m2.length : 0;
    }

    function findMatchUrl(cardEl) {
        if (cardEl.tagName === 'A' && cardEl.href && !badLinkRe.test(cardEl.href)) {
            return cardEl.href;
        }
        var parentA = cardEl.closest('a[href]');
        if (parentA && parentA.href && !badLinkRe.test(parentA.href)) {
            return parentA.href;
        }
        var links = cardEl.querySelectorAll('a[href]');
        var best = '';
        for (var i = 0; i < links.length; i++) {
            var a = links[i];
            var href = a.href || '';
            if (!href || href.indexOf('javascript:') === 0 || href.slice(-1) === '#') continue;
            if (badLinkRe.test(href)) continue;
            try {
                var u = new URL(href);
                var linkHost = u.hostname.replace(/^www\./, '');
                if (linkHost && linkHost !== host && linkHost.indexOf('xoilac') === -1) continue;
            } catch (e) {}

            var lh = href.toLowerCase();
            if (lh.indexOf('truc-tiep') !== -1 || lh.indexOf('/live') !== -1 || lh.indexOf('xem-bong-da') !== -1 || lh.indexOf('match') !== -1 || lh.indexOf('-vs-') !== -1) {
                return href;
            }
            if (!best) best = href;
        }
        return best;
    }

    var cardCandidates = [];
    var seenElements = [];

    function registerCandidateFromSeed(seedEl) {
        var cur = seedEl;
        var bestCard = null;
        while (cur && cur !== document.body && cur !== document.documentElement) {
            var r = cur.getBoundingClientRect();
            var txt = (cur.innerText || '').trim();
            var tsCount = countTimestamps(txt);
            if (tsCount > 1 && r.height > 230) break;
            if (tsCount > 1 && r.width > 920) break;
            if (r.width >= 240 && r.width <= 1050 && r.height >= 88 && r.height <= 330) {
                bestCard = cur;
            }
            cur = cur.parentElement;
        }
        if (bestCard && seenElements.indexOf(bestCard) === -1) {
            seenElements.push(bestCard);
            cardCandidates.push(bestCard);
        }
    }

    var anchors = document.querySelectorAll('a[href]');
    for (var aIdx = 0; aIdx < anchors.length; aIdx++) {
        var anc = anchors[aIdx];
        var h = (anc.href || '').toLowerCase();
        if (!h || badLinkRe.test(h)) continue;
        if (h.indexOf('truc-tiep') !== -1 || h.indexOf('/live') !== -1 || h.indexOf('xem-bong-da') !== -1 || h.indexOf('-vs-') !== -1 || anc.closest('[class*="match"]')) {
            registerCandidateFromSeed(anc);
        }
    }

    var allNodes = document.querySelectorAll('span, div, p, time');
    for (var nIdx = 0; nIdx < allNodes.length; nIdx++) {
        var nd = allNodes[nIdx];
        if (nd.children.length === 0) {
            var t = (nd.textContent || '').trim();
            if (/^\d{1,2}:\d{2}\s*-\s*\d{1,2}[.\/-]\d{1,2}$/.test(t)) {
                registerCandidateFromSeed(nd);
            }
        }
    }

    var results = [];
    var seenUrls = {};

    for (var cIdx = 0; cIdx < cardCandidates.length; cIdx++) {
        var card = cardCandidates[cIdx];
        var cr = card.getBoundingClientRect();
        if (cr.width < 200 || cr.height < 80) continue;

        var matchUrl = findMatchUrl(card);
        if (!matchUrl) continue;

        var leafTexts = [];
        var images = [];
        var subEls = card.querySelectorAll('*');

        for (var i = 0; i < subEls.length; i++) {
            var el = subEls[i];
            var er = el.getBoundingClientRect();
            if (er.width < 2 || er.height < 2) continue;

            var relX = ((er.left + er.width / 2) - cr.left) / cr.width;
            var relY = ((er.top + er.height / 2) - cr.top) / cr.height;
            if (relX < -0.05 || relX > 1.05 || relY < -0.08 || relY > 1.08) continue;

            var imgUrl = resolveImgUrl(el);
            if (imgUrl && !badLinkRe.test(imgUrl)) {
                var aspect = er.width / Math.max(1, er.height);
                var isAdBanner = (relY > 0.65 && relX > 0.72 && aspect > 2.0 && er.width > 52);
                if (!isAdBanner) {
                    images.push({
                        url: imgUrl,
                        relX: relX,
                        relY: relY,
                        w: er.width,
                        h: er.height,
                        left: er.left,
                        right: er.right
                    });
                }
            }

            if (el.tagName !== 'SCRIPT' && el.tagName !== 'STYLE') {
                var ownText = '';
                for (var ch = 0; ch < el.childNodes.length; ch++) {
                    if (el.childNodes[ch].nodeType === 3) {
                        ownText += el.childNodes[ch].nodeValue;
                    }
                }
                ownText = ownText.replace(/\s+/g, ' ').trim();
                if (ownText.length > 0 && !badLinkRe.test(ownText)) {
                    leafTexts.push({
                        text: ownText,
                        relX: relX,
                        relY: relY,
                        left: er.left,
                        top: er.top,
                        el: el
                    });
                }
            }
        }

        var kickoffTime = '';
        var statusText = '';
        var isLiveBg = false;
        var leagueName = '';
        var leagueLogo = '';

        for (var i = 0; i < images.length; i++) {
            if (images[i].relY <= 0.30 && images[i].relX < 0.35) {
                leagueLogo = images[i].url;
                break;
            }
        }

        for (var i = 0; i < leafTexts.length; i++) {
            var lt = leafTexts[i];
            if (lt.relY > 0.32) continue;

            if (!kickoffTime && /\d{1,2}:\d{2}(\s*-\s*\d{1,2}[.\/-]\d{1,2})?/.test(lt.text) && lt.relX > 0.62) {
                kickoffTime = lt.text;
                continue;
            }
            if (!statusText && lt.relX >= 0.28 && lt.relX <= 0.72) {
                statusText = lt.text;
                var curBg = lt.el;
                for (var up = 0; up < 3 && curBg && curBg !== card; up++) {
                    var cs = window.getComputedStyle(curBg);
                    var rgb = (cs.backgroundColor || '').match(/\d+/g);
                    if (rgb && rgb.length >= 3) {
                        var rC = parseInt(rgb[0], 10), gC = parseInt(rgb[1], 10), bC = parseInt(rgb[2], 10);
                        if (gC > 110 && gC > rC + 30 && gC > bC + 20) isLiveBg = true;
                    }
                    if ((cs.backgroundImage || '').toLowerCase().indexOf('green') !== -1) isLiveBg = true;
                    curBg = curBg.parentElement;
                }
                continue;
            }
            if (!leagueName && lt.relX < 0.45) {
                leagueName = lt.text;
            }
        }

        var midImages = images.filter(function(im) {
            return im.relY > 0.24 && im.relY < 0.75 && im.w >= 18 && im.h >= 18;
        }).sort(function(a, b) { return a.relX - b.relX; });

        var homeLogoObj = null;
        var awayLogoObj = null;
        for (var i = 0; i < midImages.length; i++) {
            if (midImages[i].relX < 0.50) homeLogoObj = midImages[i];
            else if (!awayLogoObj && midImages[i].relX >= 0.50) awayLogoObj = midImages[i];
        }

        var scoreLeftBound = homeLogoObj ? (homeLogoObj.relX + 0.02) : 0.40;
        var scoreRightBound = awayLogoObj ? (awayLogoObj.relX - 0.02) : 0.60;

        var centerScoreTokens = leafTexts.filter(function(lt) {
            return lt.relY > 0.28 && lt.relY < 0.72 && lt.relX >= scoreLeftBound && lt.relX <= scoreRightBound;
        }).sort(function(a, b) { return a.left - b.left; });

        var scoreCombined = centerScoreTokens.map(function(t) { return t.text; }).join(' ').trim();
        var homeScore = '';
        var awayScore = '';
        var hasScore = false;

        var sm = scoreCombined.match(/(\d+)\s*[:\-]\s*(\d+)/);
        if (sm) {
            homeScore = sm[1];
            awayScore = sm[2];
            hasScore = true;
        } else {
            var numsOnly = scoreCombined.match(/\d+/g);
            if (numsOnly && numsOnly.length >= 2) {
                homeScore = numsOnly[0];
                awayScore = numsOnly[1];
                hasScore = true;
            }
        }

        var homeTextLimit = homeLogoObj ? homeLogoObj.relX - 0.01 : 0.40;
        var awayTextLimit = awayLogoObj ? awayLogoObj.relX + 0.01 : 0.60;

        var homeNameParts = leafTexts.filter(function(lt) {
            return lt.relY > 0.28 && lt.relY < 0.72 && lt.relX < homeTextLimit;
        }).map(function(t) { return t.text; });

        var awayNameParts = leafTexts.filter(function(lt) {
            return lt.relY > 0.28 && lt.relY < 0.72 && lt.relX > awayTextLimit;
        }).map(function(t) { return t.text; });

        var homeName = homeNameParts.join(' ').trim();
        var awayName = awayNameParts.join(' ').trim();

        if (!homeName || !awayName) continue;

        var uniqueKey = matchUrl + '|' + homeName + '|' + awayName;
        if (seenUrls[uniqueKey]) continue;
        seenUrls[uniqueKey] = true;

        var bottomLeftTexts = leafTexts.filter(function(lt) {
            return lt.relY >= 0.69 && lt.relX < 0.38;
        }).sort(function(a, b) { return a.left - b.left; });

        var statsJoined = bottomLeftTexts.map(function(t) { return t.text; }).join(' ');
        var htScore = '';
        var corners = '';
        var yellowCards = '';

        var htMatch = statsJoined.match(/HT\s*(\d+\s*-\s*\d+)/i);
        var remainStats = statsJoined;
        if (htMatch) {
            htScore = htMatch[1].replace(/\s*-\s*/, ' - ');
            remainStats = statsJoined.replace(htMatch[0], ' ');
        }
        var pairMatches = remainStats.match(/\d+\s*-\s*\d+/g);
        if (pairMatches) {
            if (pairMatches.length >= 1) corners = pairMatches[0].replace(/\s*-\s*/, ' - ');
            if (pairMatches.length >= 2) yellowCards = pairMatches[1].replace(/\s*-\s*/, ' - ');
        }

        var blvAvatar = '';
        for (var i = 0; i < images.length; i++) {
            var im = images[i];
            if (im.relY >= 0.68 && im.relX >= 0.32 && im.relX <= 0.68 && im.w <= 56) {
                blvAvatar = im.url;
                break;
            }
        }

        var blvName = '';
        var blvExtra = '';
        var bottomCenterTexts = leafTexts.filter(function(lt) {
            return lt.relY >= 0.69 && lt.relX >= 0.36 && lt.relX <= 0.66;
        }).sort(function(a, b) { return a.left - b.left; });

        for (var i = 0; i < bottomCenterTexts.length; i++) {
            var bt = bottomCenterTexts[i].text;
            if (bt === '|' || bt === '▸' || bt === '>') continue;
            if (/^\+\d+/.test(bt)) {
                blvExtra = bt.replace(/[▸>]/g, '').trim();
            } else if (!blvName && bt.length >= 2 && !/^\d+(\.\d+)?$/.test(bt)) {
                blvName = bt;
            }
        }

        var oddsNodes = leafTexts.filter(function(lt) {
            return lt.relY >= 0.69 && lt.relX > 0.62 && lt.relX < 0.89 && /^[+\-]?\d+(\.\d+)?(\/\d+(\.\d+)?)?$/.test(lt.text);
        });

        var oddsCols = ['', '', ''];
        if (oddsNodes.length >= 6) {
            oddsNodes.sort(function(a, b) { return a.left - b.left; });
            var c1 = oddsNodes.slice(0, 2).sort(function(a, b) { return a.top - b.top; });
            var c2 = oddsNodes.slice(2, 4).sort(function(a, b) { return a.top - b.top; });
            var c3 = oddsNodes.slice(4, 6).sort(function(a, b) { return a.top - b.top; });
            oddsCols[0] = c1[0].text + '\n' + c1[1].text;
            oddsCols[1] = c2[0].text + '\n' + c2[1].text;
            oddsCols[2] = c3[0].text + '\n' + c3[1].text;
        }

        var stLower = (statusText || '').toLowerCase();
        var isFinished = /^(ft|kết thúc|hết giờ)$/i.test(stLower);
        var isLive = !isFinished && (
            isLiveBg ||
            stLower.indexOf('hiệp') !== -1 ||
            stLower === 'ht' ||
            stLower.indexOf('live') !== -1 ||
            stLower.indexOf('đang đá') !== -1 ||
            stLower.indexOf('phút') !== -1 ||
            stLower.indexOf("'") !== -1
        );

        var category = 'UPCOMING';
        if (isLive) {
            category = 'LIVE';
        } else if (isFinished) {
            category = 'SCHEDULE';
        }

        if (!statusText) {
            statusText = isLive ? 'Đang trực tiếp' : 'Sắp diễn ra';
        }

        results.push({
            leagueName: leagueName || 'BÓNG ĐÁ TRỰC TIẾP',
            leagueLogo: leagueLogo,
            statusText: statusText,
            kickoffTime: kickoffTime,
            homeName: homeName,
            homeLogo: homeLogoObj ? homeLogoObj.url : '',
            awayName: awayName,
            awayLogo: awayLogoObj ? awayLogoObj.url : '',
            homeScore: hasScore ? homeScore : '',
            awayScore: hasScore ? awayScore : '',
            hasScore: hasScore,
            htScore: htScore,
            corners: corners,
            yellowCards: yellowCards,
            blvName: blvName,
            blvAvatar: blvAvatar,
            blvExtra: blvExtra,
            odds1: oddsCols[0],
            odds2: oddsCols[1],
            odds3: oddsCols[2],
            isLive: isLive,
            category: category,
            url: matchUrl
        });
    }

    return JSON.stringify(results);
})();
