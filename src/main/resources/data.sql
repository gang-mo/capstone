insert ignore into restaurants (id, name, address, region, latitude, longitude, image_url, categories, tags, price_level, created_at)
values
('seed-001', '연남 식탁', '서울 마포구 연남동', '서울', 37.5625, 126.9211, '', '한식,데이트,혼밥', '정갈한,분위기좋은,재방문', 2, current_timestamp),
('seed-002', '부산 바다국수', '부산 해운대구 중동', '부산', 35.1631, 129.1636, '', '면요리,로컬,가성비', '든든한,가성비,빠른식사', 1, current_timestamp),
('seed-003', '제주 노을테이블', '제주 제주시 애월읍', '제주', 33.4622, 126.3091, '', '양식,뷰맛집,기념일', '분위기좋은,사진맛집,여유로운', 3, current_timestamp),
('seed-004', '성수 미식공방', '서울 성동구 성수동', '서울', 37.5446, 127.0557, '', '퓨전,와인,모임', '맛집,서비스좋은,새로운', 3, current_timestamp),
('seed-005', '대전 온기밥상', '대전 서구 둔산동', '대전', 36.3510, 127.3787, '', '백반,가성비,가족', '푸짐한,친절한,가성비', 1, current_timestamp);
