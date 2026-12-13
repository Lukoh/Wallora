# Wallora 인증 서버 연동 안내

이 폴더에는 연동 문서만 포함되어 있습니다. 개발용 모의 계정은 앱의 디버그 빌드에서 AUTH_BRIDGE를 비워 두면 사용할 수 있습니다. 실제 소셜 로그인에는 별도로 배포한 HTTPS 인증 서버가 필요합니다.

## 환경 변수

| 항목 | 앱과 서버에 공통으로 설정 | 서버에만 설정 |
| --- | --- | --- |
| 서비스 주소 | `AUTH_BRIDGE=https://auth.example.org`를 실제 HTTPS 주소로 변경 | `PORT` 선택 |
| Google | `GOOGLE_WEB_CLIENT_ID` | 웹 클라이언트 ID로 ID 토큰 검증 |
| 카카오 | `KAKAO_REST_API_KEY` | 제공자 설정에 따라 `KAKAO_CLIENT_SECRET` |
| Facebook | `FACEBOOK_APP_ID` | `FACEBOOK_CLIENT_SECRET` |
| Unsplash | 사용 허가 확인 후 `UNSPLASH_APPROVED=true`와 `UNSPLASH_ACCESS_KEY` | `UNSPLASH_SECRET_KEY` |

앱에서는 프로젝트 루트의 `local.properties`, 서버에서는 프로세스 환경 변수를 사용합니다. Google 로그인을 위해 Android 패키지명과 서명 인증서 지문도 제공자 콘솔에 등록하세요. Google 이외의 제공자 콘솔에는 아래 주소의 도메인을 실제 서비스 도메인으로 바꿔 등록합니다. 앱과 서버 주소가 일치해야 합니다.

- `https://auth.example.org/callback/kakao`
- `https://auth.example.org/callback/facebook`
- `https://auth.example.org/callback/unsplash`

웹 인증은 제공자의 코드를 서버에 두고 2분짜리 일회용 교환권을 `wallora://oauth/{provider}`로 돌려줍니다. 기기는 요청 당시의 발급처와 계정, 목적, 상태값, 경과 시간(최대 10분)을 검사합니다. 서버는 앱이 보관한 임의값의 해시를 대조하고 교환권을 폐기합니다. Google은 Credential Manager가 받은 ID 토큰의 서명, 대상, nonce와 이메일 확인 여부를 서버에서 검증합니다.
