# 0.1.20 모듈 5개 추가

Minecraft 1.20.1 Fabric 개발 어댑터에 다음 HUD 모듈을 추가했다. 새 모듈은 기존 설정 파일에서도 기본 비활성화다. 우측 Shift → 라일락 설정 → HUD에서 켜고 상세 설정을 연다.

| 모듈 | 동작과 설정 |
| --- | --- |
| 인벤토리 | 소지품 27칸, 선택적으로 핫바 9칸 추가. 6/9열, 개수, 내구도 막대, 빈칸 압축, 빈 소지품 숨김. 아이템은 실제 ItemStack 아이콘을 사용한다. |
| 방패 상태 | 보조 손을 우선해 손에 든 방패를 표시. 내구도 수치/비율, 이름, 방어·대기 상태, 보조 손만 표시, 재사용 대기 중에만 표시. 방패가 없으면 숨긴다. 대기는 남은 쿨다운 비율이며 초 단위가 아니다. |
| 밝기 단계 | 발 위치의 블록·하늘 밝기, 두 값의 최댓값, 생물 군계. 한 줄/세로 표시. 하늘 값은 원시 하늘광 값이며 밤의 어둠을 보정한 값이나 몬스터 생성 안전 판정이 아니다. 주변 바닥에 표시하는 3D 오버레이는 별도 후속 작업이다. |
| 리소스팩 표시 | 활성 팩을 높은 적용 우선순위부터 표시. 최상위 팩 하나/최대 여섯 팩, 설명, 기본 제공 팩 포함, 제목. 표시할 팩이 없으면 숨긴다. |
| 시스템 자원 | Minecraft 프로세스 CPU와 Java 힙 메모리. 한 줄/세로, 사용량/비율, 최대·할당 힙, 항목별 표시. 사용할 수 없는 CPU 값은 숨긴다. GPU 사용률·전체 PC RAM 사용량은 제공하지 않는다. |

다섯 모듈 모두 기존 HUD 이동·모서리 드래그 크기 변경·삭제, 색상·불투명도 라이브 편집과 자동 저장을 사용한다. 게임과 로더 API는 어댑터에만 있으며 InventoryGridLayout과 SystemReadouts는 Minecraft 클래스에 의존하지 않는다.

새 모듈은 활성화 또는 해당 상세 화면 미리보기 중에만 데이터를 수집한다. 리소스팩·시스템 자원은 초당 한 번 갱신하고 관련 표시 옵션 변경 시 다음 틱에 새 구성을 반영한다. 다른 세 모듈은 클라이언트 틱 스냅샷을 사용하며, 아이템 스냅샷은 복사본이다.

## Dawn 참고

제공된 dawn-source.zip에서 jgy.java(INVENTORY), yrj.java(SHIELD_STATUS), idx.java(LIGHT_LEVEL_OVERLAY), bvc.java(PACK_DISPLAY), jzd.java(SYSTEM_RESOURCES)의 모듈 및 설정 선언을 읽었다. 개수·내구도·표시 항목 선택과 설명 표시 구조를 참고했다. 이번 기능 범위는 위 표를 따른다.

## 변경 위치

- client-core: HudModule, ClientModule, HudOption, SystemReadouts.
- client-ui: InventoryGridLayout.
- Fabric 어댑터: ExtendedHudValues, HudContent, HudBox, RichHudValues, 미리보기 화면의 모듈 식별.
- 언어 리소스: 다섯 모듈 이름·설명·모드·옵션의 한국어/영어 번역.
- 검사: ModuleBatchRegression, ModuleSmokeTest 및 기존 검사 연결.

## 검증과 실행

어댑터 디렉터리에서 실행한다.

```powershell
.\gradlew.bat build --console=plain
.\gradlew.bat runClient -PlilacModuleSmokeTest=true --console=plain
```

build는 기존 설정·라이브 외형 검사와 함께 슬롯 순서/범위/중복, 빈칸·핫바 처리, 6/9열 크기, 자원 수치의 예외 값, 새 모듈 설정·스타일·배치 복원을 검사한다.

선택적 개발 실행 검사는 실제 소지품을 건드리지 않고 별도 아이템을 화면 밖에서 그린다. 인벤토리 아이콘·개수·내구도, 배율, 빈 HUD, 방패 아이콘, 번역 키, 활성 팩 메타데이터를 확인한다. 일반 runClient와 배포 실행에서는 이 검사를 수행하지 않는다.

실제 플레이 중 아이템 이동·방패 사용/비활성화·리소스팩 변경·화면 배치·입력은 사용자 확인이 필요하다. 게임 시작 로그 및 화면 밖 그리기 검사는 이 확인을 대신하지 않는다.

API 참고: [ResourcePackManager](https://maven.fabricmc.net/docs/yarn-1.20.1%2Bbuild.10/net/minecraft/resource/ResourcePackManager.html), [JDK OperatingSystemMXBean](https://docs.oracle.com/en/java/javase/17/docs/api/jdk.management/com/sun/management/OperatingSystemMXBean.html).

검증 결과: build/coreRegression 통과. 0.1.20 개발 클라이언트 시작 및 Indigo 렌더러 초기화 확인. 선택적 ModuleSmokeTest 통과. 해당 검사에서 아이템/폰트 텍스처 오류 없음. 실제 게임 입력과 플레이 중 동작은 미검증.

