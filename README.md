# Lilac Mod

Minecraft Java Edition용 Lilac Client 인게임 모드 소스입니다. 현재 개발 대상은 **Minecraft 1.20.1 Fabric**, 모드 버전은 **0.1.31**입니다.

## 구현 현황

- 42개 모듈: FPS·좌표·상태 HUD, 줌·시점, 조준점, 환경 표시, 스코어보드, 아이템 툴팁 등
- 우측 Shift 메뉴, 모듈 상세 설정, HUD 드래그·크기 변경·자석 스냅
- HUD 프리셋 저장·불러오기·이름 변경·복사·삭제
- 색상·불투명도 라이브 편집과 게임 인스턴스별 설정 저장·손상 복구

모듈마다 남은 차이와 수동 검증 항목이 있습니다. 구현 개수가 전체 기능의 완성이나 실제 플레이 검증 완료를 의미하지 않습니다.

## 빌드와 개발 실행

PowerShell에서 다음과 같이 실행합니다. 기존 개발 검증은 JDK 21에서 수행했으며 공통 소스는 Java 8, 어댑터는 Java 17 대상으로 컴파일합니다.

```powershell
cd adapters/1.20.1-fabric
.\gradlew.bat build --console=plain
.\gradlew.bat runClient --console=plain
```

선택적 모듈·렌더 검사:

```powershell
.\gradlew.bat runClient -PlilacModuleSmokeTest=true --console=plain
```

배포 JAR는 `adapters/1.20.1-fabric/build/libs/`에 생성됩니다. Fabric 1.20.1과 Fabric API가 필요합니다. 고정 의존성과 사용 방법은 [어댑터 README](adapters/1.20.1-fabric/README.md)를 확인하세요.

## 소스 구조

| 경로 | 역할 |
| --- | --- |
| `client-core/` | 설정·기능 상태·저장·독립 계산 로직 |
| `client-ui/` | 공통 배치·테마·스크롤·HUD 스냅 |
| `adapters/1.20.1-fabric/` | 게임 진입점·렌더링·입력·Minecraft API 및 Mixin |
| `docs/` | 지원 목표·설계·개발 일지·모듈 검토 및 검증 기록 |

런처는 [별도 저장소](https://github.com/HandsomeBisu/Lilac-Client-launcher)에서 관리합니다. 이 저장소에는 런처, 개발용 게임 데이터, 계정 정보, 빌드 캐시 및 생성 JAR를 포함하지 않습니다.

## 개발 기록과 지원 목표

- [현재 모듈 구현 및 검증 기록](docs/MODULE_IMPLEMENTATION_AUDIT.md)
- [전체 모듈 상태 카탈로그](docs/MODULE_STATUS.json)
- [개발 일지](docs/DEVELOPMENT_JOURNAL.md)
- [지원 버전 및 로더](docs/SUPPORT_MATRIX.md)
- [설계 문서](docs/DEVELOPMENT_PLAN.md)

지원 목표는 총 19개 Minecraft 버전입니다. 현재 1.20.1 Fabric 외의 조합은 계획 상태이며, 모든 버전에 동일한 JAR가 동작한다고 가정하지 않습니다. 별도 인스턴스 설치, 실제 게임 입력 및 외부 모드 조합의 검증 결과는 자동 빌드·초기화 검사와 구분합니다.

폰트의 라이선스 고지는 [Pretendard 라이선스](adapters/1.20.1-fabric/src/client/resources/assets/lilac/font/pretendard-license.txt)에 포함되어 있습니다. 외부 참고 자료의 출처와 남은 구현 차이는 검토 문서에 기록했습니다.
