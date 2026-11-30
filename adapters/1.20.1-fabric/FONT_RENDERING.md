# Pretendard 렌더링

Pretendard ExtraBold 800과 기존 논리 글자 너비를 유지한다. 기본 TTF 리소스는 폴백이며, 라일락 전용 TextRenderer는 GUI 배율과 현재 HUD 행렬 배율을 곱한 해상도로 글리프를 생성한다. 축에 정렬된 글자는 쿼드와 시작 위치를 물리 픽셀에 맞춘다. 가장자리의 회색조 안티앨리어싱은 유지한다.

- 배율별 FontStorage는 최대 8개를 재사용한다. 교체 전에는 대기 중인 버텍스를 제출한다.
- 리소스 재로딩과 클라이언트 종료 때 네이티브 폰트와 아틀라스를 해제한다.
- 배율 정밀도는 0.01이며 지원 밀도는 GUI 단위당 0.5~16픽셀이다.
- Pretendard에 없는 문자는 기존 리소스 폰트로 대체한다. 회전된 글자는 위치 스냅을 생략한다.
- 바닐라 채팅 등 바닐라 TextRenderer에서 그리는 메시지에는 이 전용 렌더러가 적용되지 않는다.

## 검증

```powershell
.\gradlew.bat build --console=plain
.\gradlew.bat runClient -PlilacFontSmokeTest=true --console=plain
```

`build`의 coreRegression에 GUI/HUD 밀도 및 이동·배율을 포함한 픽셀 정렬 회귀 검사가 포함된다. 선택적 실행 검사는 화면 밖에서 한글·영문·공백·기호를 일반/그림자 텍스트로 GPU에 제출하고, 11회의 배율 변경과 캐시 교체·재생성, 논리 너비 유지를 확인한다. 배포 실행에는 이 검사를 수행하지 않는다.

실제 가독성과 스크롤·HUD 크기 변경의 체감은 사용자가 게임에서 확인한다. GPU 제출 검사는 시각적 품질 확인을 대신하지 않는다.

기준 API는 [Fabric Yarn 1.20.1 font 패키지](https://maven.fabricmc.net/docs/yarn-1.20.1%2Bbuild.10/net/minecraft/client/font/package-summary.html)와 고정된 로컬 Minecraft 구현이다.

0.1.18 검증 결과: build/coreRegression 통과. 개발 클라이언트에서 선택적 GPU 검사 통과. 일반 GUI 밀도 2와 HUD 137%의 밀도 2.74를 포함한 11회 배율 변경, 캐시 퇴출 및 전체 해제 후 재생성 성공. 해당 실행 로그에 폰트·텍스처 경고 없음. 게임 내 조작과 시각적 비교는 미검증.

