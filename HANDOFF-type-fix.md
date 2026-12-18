# 글자 입력 실패 수정 (2026-12-19)
- 원인(확인): 삼성 노트 입력칸이 ACTION_SET_TEXT를 거부하는데, 대체 경로(ime_commit)는 안드로이드 13+ 전용이라 노트8(API 28)에선 없었음 → set_text_failed.
- 고침: 마지막 대체로 클립보드 붙여넣기(paste) 추가(비밀번호 칸 제외, 원래 클립 복원). 노트8에서 삼성 노트 바꾸기·덧붙이기 value_matches=true.
- 구글 검색창(크롬)은 새 화면에서 set_text로 바로 성공(재현 안 됨). 미확인 원인 후보: 화면을 다시 읽으면 node_id가 낡음(stale_node).
- 자동 시험 없음: typeText는 Robolectric로 performAction을 못 시험함. 실기기로 확인.
