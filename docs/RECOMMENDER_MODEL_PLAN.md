# TasteMap 추천 모델 개발안

## 결론

외부 리뷰로 음식점 특성 추출 모델을 먼저 학습하고, 서비스 데이터가 쌓이면 자체 데이터로 미세조정하는 방식은 콜드스타트 해결책으로 적합하다. 단, 외부 블로그만으로 개인화 추천 모델을 학습했다고 표현하지 않는다.

현재 Java 점수식은 **설명 가능한 baseline 추천 모델**로 유지한다. ML 모델은 리뷰 문장에서 식당의 특성을 만드는 역할부터 도입한다.

## 권장 MVP: LLM 하이브리드

초기에는 라벨 데이터가 부족하므로 파인튜닝부터 시작하기보다 LLM을 batch 추출기로 사용한다.

현재 구현 기본 모델은 `gpt-5.4-mini`다. OpenAI Responses API의 Structured Outputs(`json_schema`)를 사용하며 응답 저장은 `store=false`로 설정한다. 모델은 `OPENAI_MODEL` 환경변수로 교체할 수 있다.

```text
허가된 외부 리뷰
  → LLM 구조화 추출(JSON schema)
  → 식당 5축 벡터 집계
  → Java의 결정론적 개인화 점수 계산
  → 근거 문장을 포함한 추천 이유
```

LLM의 역할:

- 리뷰 문장에서 맛/분위기/서비스/가격 언급 탐지
- 각 항목의 1~5점 추정
- 점수를 뒷받침하는 원문 구간 추출
- 광고성 표현 위험도와 모델 confidence 출력

LLM에 맡기지 않는 역할:

- 전체 식당의 최종 순위 결정
- 사용자 가중치 임의 변경
- 근거에 없는 추천 이유 생성

리뷰는 수집 시 한 번 batch 분석하고 결과 JSON을 저장한다. 매 추천 요청마다 원문 전체를 LLM에 보내지 않아 비용, 지연, 비결정성을 줄인다. 외부 리뷰 텍스트는 신뢰할 수 없는 입력으로 취급해 LLM에 도구 권한을 주지 않고 허용된 JSON schema만 출력하게 한다.

현재 앱에서는 자체 리뷰 저장 트랜잭션이 끝난 뒤 비동기로 한 번 분석해 `review_analyses` 테이블에 저장한다. API 키가 없거나 호출에 실패하면 분석만 건너뛰고 리뷰 저장과 baseline 추천은 계속 동작한다.

LLM 출력은 ground truth가 아니다. 사람이 라벨링한 별도 test set으로 검증하고, LLM이 생성한 라벨은 사람이 표본 검수한 뒤 학습 후보 데이터로만 사용한다.

## 1단계: 외부 데이터로 식당 특성 추출

### 모델이 풀 문제

입력:

```text
"파스타는 정말 맛있었지만 직원 호출이 너무 늦었고 가격은 조금 비쌌다."
```

출력:

```json
{
  "taste": 0.92,
  "vibe": null,
  "service": 0.18,
  "price": 0.27
}
```

추천 과제가 아니라 **속성 기반 감성 분석(ABSA)** 과제다.

### 후속 경량 모델

- 시작 모델: LLM의 검수된 구조화 결과로 `klue/roberta-small` 또는 `klue/bert-base` 미세조정
- Head A: 문장에 맛/분위기/서비스/가격 항목이 존재하는지 multi-label 분류
- Head B: 존재하는 각 항목의 부정/중립/긍정 분류 또는 1~5점 회귀
- Java 서버와 분리된 Python inference API로 배포하고 LLM batch 추출을 점진적으로 대체

KLUE는 한국어 NLU benchmark와 사전학습 모델을 공개하고 있으며 CC BY-SA 4.0 라이선스를 명시한다.

## 데이터 구성

### 권장 우선순위

1. 사용 허가와 라이선스가 명확한 공개 리뷰 데이터
2. 제휴 또는 직접 동의를 받은 리뷰
3. 공식 검색 API가 제공하는 범위의 제목/요약 메타데이터
4. 무단 전체 본문 크롤링은 사용하지 않음

네이버 블로그 검색 API는 검색 결과의 제목, 링크, 설명 등을 반환하는 검색 API다. 검색 결과 링크를 따라가 전체 본문을 대량 수집해 재배포·학습하는 권한까지 자동으로 주는 것은 아니므로 별도 이용조건과 저작권 검토가 필요하다.

### 최소 라벨 규모

- PoC: 2,000문장
- 항목별 최소 300개 이상의 유효 라벨
- 20%는 두 명이 독립 라벨링하고 Cohen's kappa로 일치도 확인
- train/validation/test = 70/15/15
- 같은 블로그 작성자와 같은 식당이 서로 다른 split에 섞이지 않도록 group split

### 라벨 스키마

| 필드 | 값 |
| --- | --- |
| source | public, partner, own_receipt |
| restaurant_id | 식당 식별자 |
| sentence | 리뷰 문장 |
| aspect | taste, vibe, service, price |
| sentiment | negative, neutral, positive |
| sponsored | 광고/협찬 여부 |
| labeled_by | human, weak_label |

LLM이나 규칙으로 만든 weak label은 학습 후보 생성에만 쓰고, test set은 전부 사람이 검수한다.

## 2단계: 식당 벡터 생성과 추천

리뷰 모델 출력은 식당별로 집계한다.

```text
restaurant_vector = [taste, vibe, service, price, evidence_confidence]
user_vector       = normalize([taste, vibe, service, price, trust])
match_score       = 100 × weighted_similarity(user_vector, restaurant_vector)
```

- 블로그 리뷰는 광고 편향 때문에 낮은 source weight를 적용한다.
- 자체 영수증 근거 리뷰는 높은 source weight를 적용한다.
- 리뷰 수가 적으면 Bayesian average로 중립값에 수축한다.
- 추천 결과에 항목별 기여도와 데이터 출처 비율을 함께 노출한다.

## 3단계: 자체 데이터로 전환

외부 데이터를 한 번에 버리고 자체 데이터로 교체하지 않는다.

1. 외부 데이터로 pre-fine-tuning
2. 자체 영수증 리뷰로 domain fine-tuning
3. replay sampling으로 외부/자체 데이터를 함께 일부 사용해 catastrophic forgetting 방지
4. 자체 데이터 비중을 20% → 50% → 80%로 올리며 성능 비교
5. 자체 test set 성능이 baseline보다 좋아진 시점에 새 모델 승격

사용자 클릭·저장·상세조회·방문확인 데이터가 쌓이면 그때 개인화 ranking 모델을 별도로 학습한다. 블로그 텍스트는 식당 특성 추출용이고, 사용자 행동 데이터는 개인화 순위 학습용이다.

## 평가 기준

### 리뷰 모델

- Aspect detection: Macro F1
- Sentiment: Macro F1, MAE
- 광고/비광고, 외부/자체 데이터별 성능을 따로 보고

### 추천 모델

- Offline: Precision@5, Recall@5, NDCG@5
- Online: 추천 클릭률, 저장률, 방문확인률
- 사용자 조사: 만족도와 추천 이유 이해도(각 5점)
- 비교군: 개인화 없는 보정 평균 별점순

## 발표에서 사용할 표현

> 초기 데이터 부족 문제를 해결하기 위해 외부 허가 리뷰로 한국어 속성 기반 감성 모델을 사전 학습합니다. 이 모델은 리뷰에서 맛·분위기·서비스·가격 벡터를 추출합니다. 개인화는 사용자가 직접 설정한 동일 척도 가중치로 수행하고, 자체 영수증 리뷰와 행동 데이터가 축적되면 도메인 미세조정과 학습형 랭킹으로 발전시킵니다.

피해야 할 표현:

- “블로그를 긁어서 AI가 알아서 추천한다.”
- “외부 리뷰만으로 개인 취향을 학습했다.”
- 실제 측정 없이 “정확도 90%”라고 주장한다.
