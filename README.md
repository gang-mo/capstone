# TasteMap

TasteMap은 영수증 인증 리뷰를 기본으로 하고, 맛/분위기/서비스/가성비를 나눠 평가한 뒤 사용자 성향에 맞춰 맛집을 추천하는 Spring Boot + Thymeleaf 앱입니다.

## 구조

- `src/main/java/com/tastemap/domain`: 사용자, 식당, 리뷰, 즐겨찾기, 추천 도메인
- `src/main/java/com/tastemap/repository`: Spring Data JPA 저장소
- `src/main/java/com/tastemap/service`: 성향 분석, 리뷰, 추천, 즐겨찾기, 메일 비즈니스 로직
- `src/main/java/com/tastemap/controller`: Thymeleaf 페이지 컨트롤러와 JSON API
- `src/main/resources/templates`: Thymeleaf 화면
- `src/main/resources/static/css/app.css`: 공통 UI 스타일
- `src/main/resources/data.sql`: MySQL seed 데이터
- `src/main/resources/data/korea_restaurants_minimal.json`: 한국 식당 데이터셋

## 실행

Java 17 이상, Gradle, MySQL이 필요합니다.

```sql
create database tastemap character set utf8mb4 collate utf8mb4_unicode_ci;
create user 'tastemap'@'localhost' identified by 'tastemap';
grant all privileges on tastemap.* to 'tastemap'@'localhost';
```

```bash
gradle bootRun
```

실행 후 `http://localhost:8080`으로 접속하면 됩니다.

## 환경변수

- `DB_URL`: 기본값 `jdbc:mysql://localhost:3306/tastemap?serverTimezone=Asia/Seoul&characterEncoding=UTF-8`
- `DB_USERNAME`: 기본값 `tastemap`
- `DB_PASSWORD`: 기본값 `tastemap`
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`: 메일 발송 설정
- `JPA_DDL_AUTO`: 기본값 `update`
- `SQL_INIT_MODE`: 기본값 `always`

## 핵심 기능

- 세션 기반 로그인/회원가입
- MBTI식 온보딩 질문으로 사용자 미식 성향 저장
- 식당 검색/등록
- 영수증 정보가 포함된 리뷰 작성
- 맛, 분위기, 서비스, 가성비 세분화 평점
- 영수증 인증 리뷰와 사용자 성향을 반영한 추천
- Thymeleaf 화면과 `/api/restaurants`, `/api/onboarding/questions`, `/api/recommendations` JSON API 동시 제공
