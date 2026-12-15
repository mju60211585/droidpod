# HANDOFF: DroidPod 포크로 비모 폰 조작 (2026-12-14)

## 결정 (GA)
- 폰 조작은 직접 만들지 않고 DroidPod(MIT) 포크를 쓴다. 여러 AI(Muse, Claude, Codex, Gemini)가 MCP로 같이 쓴다.
- 포크: github.com/mju60211585/droidpod, 브랜치 `bimo`, upstream v0.7.1(9b6b2bf)에 고정. 공식 APK는 쓰지 않고 소스로 빌드한다.
- Tailnet Only로 고정한다(Funnel은 코드에서 도달 불가).
- RiskGuard는 **송금만 막는다**(12-14 GA: 설정·Play 스토어·결제·삭제·설치·권한은 허용). 채팅의 보내기 버튼은 통과한다. 원래 있던 Sensitive App Guard(은행·지갑·비밀번호 앱)는 그대로 둔다.
- 리뷰어: Codex(6.2솔, high). 브랜치당 한 번. 결과는 bimo 저장소 docs/phone-control/REVIEW.md에 커밋 범위와 함께 적는다.
- 우리 앱 PhoneAgentService.kt는 S20+ 시험 통과 전까지 꺼 두기만 하고 지우지 않는다. 실패하면 되돌리고 DroidPod는 일부 코드만 빌려 쓴다.

## 빌드
```
export PATH=/opt/homebrew/bin:$PATH   # go 1.27.5 (brew), JDK는 /opt/homebrew/opt/openjdk@17
cd tsfunnel && go test ./... && CGO_ENABLED=0 GOOS=android GOARCH=arm64 go build -ldflags="-s -w" -o libtsfunnel.so .
cd ../android-app && ./test.sh && ./build.sh   # → build/droidpod.apk
```
Robolectric 시험은 Maven이 없어 못 돌렸다. Funnel 기본값을 전제로 한 기존 골든과 HomeScreenTest는 다시 만들어야 할 수 있다.

## 에뮬레이터
- BIMO_USAGE_API36(emulator-5554)에 설치하고 알림·접근성·알림 접근·배터리 권한을 adb로 켰다. BIMO_API36은 /data가 가득 차서 쓰지 않았다.
- Tailscale 로그인은 GA가 해야 한다. URL은 `adb logcat -d | grep login.tailscale.com`으로 찾는다.
- MCP 시험 클라이언트: scratchpad의 dp.mjs(Device Flow, 0600 cred). `node dp.mjs pair https://<host>.ts.net/mcp`를 돌리면 VERIFY URL과 USER_CODE가 나온다. GA가 동의 페이지에서 앱에 표시된 6자리 페어링 코드를 넣어야 한다. 그다음 `node dp.mjs list`, `node dp.mjs call phone_status '{}'`를 돌린다. 이 스크립트는 HANDOFF 옆에 tools/dp.mjs로도 복사해 두었다.

## 남은 일
1. Tailscale 로그인 → 페어링 → 도구 13개 실측. 결과는 표로 정리한다(계산기 123×456=56,088, 송금 단어 거절 확인).
2. Codex 리뷰(포크 커밋 4204ec1..HEAD) → REVIEW.md.
3. 허브 MCP 관문: 허브만 DroidPod에 붙는다. 읽기는 통과시키고, click·type·scroll·reply는 phone-control.hash 잠금·허락·기록(~/.bimo-hub/phone-control.log)을 거친다. bimo.phone.*(app/lib/phone/phone_agent.dart)도 관문으로 보낸다. scrcpy 실시간 화면은 유지한다.
4. S20+ 24시간 시험(삼성 배터리 관리, 접근성 풀림 여부).
5. 앱 합치기(DroidPod를 비모 앱에 넣을지)는 S20+ 시험이 끝난 뒤에 정한다. 이유는 대화 기록 참고.

## 2026-12-14 새벽 진행 (여기서부터 이어받기)
- 완료: Tailscale 로그인, MCP 페어링, 도구 13개 실측, Codex 리뷰. 기록은 bimo 브랜치 `docs/phone-control-review`(worktree bimo-wt/phone-control-review)의 docs/phone-control/{MEASURE,REVIEW}.md.
- 리뷰 결론: 병합 보류. 다음 일 ①: TDD로 고치기 — 좌표 클릭·스와이프·node_id 제스처의 실제 대상 검사, append 결합 값·IME 대상 검사, dp.mjs 토큰 취급. 알림/딥링크·다국어는 범위를 GA와 정할 만함. 고친 뒤 ./test.sh 통과로 끝(재리뷰 없음).
- 다음 일 ②: 허브 MCP 관문(위 "남은 일" 3번). 허브 권한 변경이므로 리뷰어는 GA에게 다시 묻는다.
- 페어링 토큰은 세션 scratchpad에만 있어 새 스레드는 다시 페어링해야 한다(10분 안 걸림, 6자리 코드는 에뮬레이터 화면, 승인은 GA 아이폰).
- 에뮬레이터는 BIMO_USAGE_API36. 앱 force-stop 시 접근성이 꺼지니 `adb shell settings put secure enabled_accessibility_services me.hyunseob.droidpod/.PhoneAccessibilityService`.

## 2026-12-14 리뷰 수정 + 허브 관문
- 리뷰 지적 수정 끝(b17c58e, 8045c70, cf0428d). test.sh 0 실패, 에뮬레이터 설치 확인. 재리뷰 없음.
- 허브 MCP 관문: bimo 저장소 `feat/phone-mcp-gateway`(안 합침). docs/phone-gateway/HANDOFF.md 참고. GA가 리뷰어를 정해야 리뷰·합침.
- 남은 일: 허브 페어링(hub/scripts/droidpod-pair.ts, GA 승인 필요) 후 도구 실측, Muse의 bimo.phone.* 경유, Gemini 연결, S20+ 24시간 시험.

## 2026-12-15 노트8 실기기 (이어받기)
- DroidPod·허브 페어링 끝, 도구 시험·송금 차단 확인. 결과: bimo 브랜치 docs/note8-droidpod의 docs/testing/REAL_DEVICE_LOG.md.
- 남은 일: (GA) 맥에서 `cd bimo-wt/hub-run/hub && node --disable-warning=ExperimentalWarning scripts/phone-control-code.ts`로 코드 만들고 HUB_PHONE_CONTROL=1로 허브 재시작 → 관문 허락 카드로 실제 호출 시험. bimo.phone.*(Muse)를 DroidPod로 옮기기(리뷰어 GA 결정). ISOLATION 안 A 결정. 안드로이드 9는 화면 캡처 안 됨.
