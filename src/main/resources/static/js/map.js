(function(){
  const DEFAULT_CENTER = [36.45, 127.95];
  const DEFAULT_ZOOM = 7;
  const MIN_ZOOM_FOR_ALL = 10;
  const MARKER_LIMIT = 180;

  let map = null;
  let markerGroup = null;
  let searchTimer = null;
  let moveTimer = null;
  let requestSeq = 0;
  let hasUserMovedMap = false;

  function init() {
    const mapEl = document.getElementById('map');
    if (!mapEl || !window.L) return;

    map = L.map('map', {
      preferCanvas: true,
      zoomControl: false
    }).setView(DEFAULT_CENTER, DEFAULT_ZOOM);

    L.control.zoom({position: 'bottomright'}).addTo(map);

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; OpenStreetMap contributors'
    }).addTo(map);

    markerGroup = createMarkerLayer();
    map.addLayer(markerGroup);

    const regionInput = document.getElementById('region-input');
    const keywordInput = document.getElementById('keyword-input');
    const searchForm = document.getElementById('search-form');

    updateStatus('지역을 고르거나 지도를 확대하면 주변 맛집만 표시돼요.');

    const params = new URLSearchParams(window.location.search);
    const initialRegion = params.get('region') || valueOf(regionInput, '전체');
    const initialKeyword = params.get('keyword') || valueOf(keywordInput, '');
    setRegionValue(regionInput, initialRegion);

    if (hasSearchContext(initialRegion, initialKeyword)) {
      loadMarkers({fit: true});
    }

    document.addEventListener('tastemap:region-change', () => loadMarkers({fit: true}));

    if (searchForm) {
      searchForm.addEventListener('submit', () => {
        clearTimeout(searchTimer);
      });
    }

    if (keywordInput) {
      keywordInput.addEventListener('input', () => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(() => loadMarkers({fit: true}), 360);
      });
    }

    map.on('movestart', () => {
      hasUserMovedMap = true;
    });

    map.on('moveend zoomend', () => {
      clearTimeout(moveTimer);
      moveTimer = setTimeout(() => loadMarkers({fit: false}), 260);
    });
  }

  function createMarkerLayer() {
    if (L.markerClusterGroup) {
      return L.markerClusterGroup({
        chunkedLoading: true,
        chunkInterval: 80,
        chunkDelay: 20,
        removeOutsideVisibleBounds: true,
        showCoverageOnHover: false,
        spiderfyOnMaxZoom: true,
        maxClusterRadius: 44,
        disableClusteringAtZoom: 16
      });
    }
    return L.layerGroup();
  }

  function loadMarkers(options) {
    if (!markerGroup) return;

    const region = currentRegion();
    const keyword = currentKeyword();
    const hasContext = hasSearchContext(region, keyword);

    if (!hasContext && map.getZoom() < MIN_ZOOM_FOR_ALL) {
      markerGroup.clearLayers();
      updateStatus('지도를 조금 더 확대하면 현재 화면의 맛집만 불러와요.');
      return;
    }

    const seq = ++requestSeq;
    const q = new URLSearchParams();
    q.set('region', region || '전체');
    q.set('limit', String(MARKER_LIMIT));
    if (keyword) q.set('keyword', keyword);

    if (!hasContext || hasUserMovedMap) {
      const b = map.getBounds();
      q.set('south', b.getSouth().toFixed(6));
      q.set('north', b.getNorth().toFixed(6));
      q.set('west', b.getWest().toFixed(6));
      q.set('east', b.getEast().toFixed(6));
    }

    updateStatus('맛집을 불러오는 중...');

    fetch('/api/restaurants?' + q.toString())
      .then(r => r.json())
      .then(data => {
        if (seq !== requestSeq) return;

        const list = (data.restaurants || []).filter(item => item.latitude != null && item.longitude != null);
        markerGroup.clearLayers();

        if (list.length === 0) {
          updateStatus('현재 조건에 표시할 맛집이 없어요.');
          return;
        }

        const bounds = [];
        const markers = list.map(item => {
          const lat = Number(item.latitude);
          const lng = Number(item.longitude);
          bounds.push([lat, lng]);

          const marker = L.circleMarker([lat, lng], {
            radius: 7,
            weight: 2,
            color: '#03c75a',
            fillColor: '#03c75a',
            fillOpacity: 0.9
          });
          marker.bindPopup(`<strong>${escapeHtml(item.name)}</strong><br>${escapeHtml(item.address || '')}`);
          return marker;
        });

        markerGroup.addLayers ? markerGroup.addLayers(markers) : markers.forEach(marker => markerGroup.addLayer(marker));
        updateStatus(`${list.length}곳 표시 중`);

        if (options && options.fit && bounds.length > 0) {
          const target = L.latLngBounds(bounds);
          if (bounds.length === 1) {
            map.setView(bounds[0], 14, {animate: false});
          } else {
            map.fitBounds(target, {padding: [36, 36], maxZoom: 14, animate: false});
          }
        }
      }).catch(err => {
        console.error('Failed to load restaurants for map', err);
        updateStatus('지도를 불러오지 못했어요. 잠시 후 다시 시도해주세요.');
      });
  }

  function currentRegion() {
    const input = document.getElementById('region-input');
    const selected = document.querySelector('.region-chip.on');
    return (valueOf(input, '') || (selected ? selected.getAttribute('data-region') : '') || '전체').trim();
  }

  function currentKeyword() {
    const input = document.getElementById('keyword-input');
    return valueOf(input, '').trim();
  }

  function hasSearchContext(region, keyword) {
    return Boolean((keyword && keyword.trim()) || (region && region !== '전체'));
  }

  function setRegionValue(input, region) {
    if (input && region) input.value = region;
  }

  function valueOf(input, fallback) {
    return input && input.value != null ? input.value : fallback;
  }

  function updateStatus(message) {
    const status = document.getElementById('map-status');
    if (status) status.textContent = message;
  }

  function escapeHtml(s){
    return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
