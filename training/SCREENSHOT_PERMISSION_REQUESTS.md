# DLSMate — запрос разрешения и сбор реальных игровых кадров

Дата: 2026-12-09  
Ветка: `native-kotlin-rebuild`

## Важное правило

Найденные ролики и изображения принадлежат их авторам/правообладателям. Публичный просмотр или наличие кадра в YouTube/Fandom не означает разрешение скачивать, извлекать кадры и использовать их для обучения ML-модели. До получения явного разрешения не импортировать эти материалы в `training/raw`.

## Кому направить запрос

- ArmouRedGG — авто-лечение: https://www.youtube.com/watch?v=M20Hl1ZzMCY и https://www.youtube.com/watch?v=HtET5zi8cYg
- Fen Gaming — чат и ввод текста: https://www.youtube.com/watch?v=UYohHTtSsuM
- ArmouRedGG — улучшения отрядов: https://www.youtube.com/watch?v=kB8weEGzGYk
- Автор/участник Doomsday Quest — скриншоты дерева талантов, упомянутые в обсуждении: https://www.reddit.com/r/DoomsdayLastSurvivors/comments/1y20qgd/i_made_a_free_guide_site_for_doomsday_last/

## Готовый запрос на английском

Hello! I'm developing DLSMate, a non-commercial Android accessibility/assistant tool for Doomsday: Last Survivors. I found your Doomsday gameplay guide and would like to ask permission to use a small number of screenshots or video frames from it to annotate and train an object-detection model that recognizes game UI elements.

The intended labels are:
1. troop healing / hospital healing UI;
2. text-entry UI (chat or another actual in-game input field);
3. ranged/shooter troop upgrade UI.

Would you explicitly allow:
- extracting selected frames or receiving original screenshots from you;
- cropping/annotating those images with bounding boxes;
- using the annotated images to train and evaluate a machine-learning model;
- distributing the resulting model and dataset, if applicable, under [please specify the license/conditions].

I will credit you as requested and will not use unrelated footage or personal/player identifiers. Please tell me the exact attribution, license, and any restrictions you require. If you do not grant ML-training permission, I will not use the material.

Thank you!

## Краткий запрос на русском

Здравствуйте! Я разрабатываю DLSMate — Android-помощник для игры Doomsday: Last Survivors. Можно ли получить ваше разрешение на использование нескольких игровых скриншотов или кадров из вашего видео для разметки и обучения модели распознавания элементов интерфейса?

Нужны реальные экраны лечения войск, ввода текста и улучшения стрелкового отряда. Материалы будут обрезаны и размечены рамками объектов. Прошу отдельно подтвердить разрешение именно на извлечение кадров, разметку и ML-обучение, а также указать требуемую атрибуцию и лицензию. Без такого разрешения изображения использоваться не будут.

## Если автор согласен

Попросить прислать оригинальные скриншоты (предпочтительно PNG) или указать разрешённый диапазон видео/таймкоды и письменно подтвердить использование для ML. Для каждого файла сохранить:

- `source_id`, исходный URL, дату получения;
- имя автора/правообладателя и ссылку на профиль;
- текст явного разрешения или точную лицензию;
- условия атрибуции, коммерческого использования и распространения производной модели;
- SHA-256 исходного файла;
- версию игры, экран и контекст;
- сведения об удалении/размытии имён игроков, чата, ID и иных персональных данных.

## Какие именно кадры нужны

| Класс | Минимальный запрос к автору | Что размечать |
|---|---|---|
| `healing` | Госпиталь/лечение раненых, список отрядов и кнопка лечения; желательно несколько состояний до/после лечения. | Саму кнопку/панель/элемент лечения согласно фактическому определению класса; не путать с навыком героя или декоративным крестом. |
| `text_input` | Открытое поле ввода сообщения/поиска с клавиатурой и без неё, фокус/нефокус. | Реальный прямоугольник поля ввода, не всю клавиатуру и не текст сообщения. |
| `war_shooter_up` | Экран улучшения/талантов стрелкового отряда, где виден именно целевой элемент. | Только подтверждённую иконку/кнопку улучшения стрелков; не общую иконку стрелкового отряда. |

Целевой ориентир для первого прохода: не менее 30–50 разнообразных изображений на каждый класс из нескольких игровых состояний и разрешений. Это стартовый ориентир, а не гарантия достаточного качества. Разделять train/val/test по исходным игровым сессиям/видео, чтобы соседние кадры не попали в разные выборки.

## Собственные снимки — самый быстрый надёжный вариант

Владелец игры может сделать снимки непосредственно на своём устройстве и загрузить сюда три серии: лечение, поле ввода текста, улучшение стрелков. Желательно PNG, полный экран, без сжатия мессенджером. Перед отправкой скрыть ник, ID, координаты, личные сообщения и другие данные аккаунта. Скриншоты пользователя можно использовать для текущей работы по разметке; отдельное согласие потребуется, если пользователь хочет публиковать датасет или распространять его.

## Статус на момент создания документа

Ни одного стороннего изображения с подтверждённым разрешением на ML-обучение пока нет. Никакие кадры из роликов не скачаны и не размечены. Нельзя считать найденные видео или фан-вики лицензированным датасетом.

## Новый корейский контакт — автор shana** (DCInside)

Пост с вложениями от 2026-10-28: https://gall.dcinside.com/mgallery/board/view/?id=igg&no=7580&page=1

В посте перечислены два оригинальных вложения: `Screenshot_20261028_130345_HealBotLite.png` (интерфейс сторонней Android-программы лечения) и `Screenshot_20261028_130449_Doomsday.png` (игровой скриншот по названию файла). Первое изображение не является нативным экраном игры и не должно использоваться для классов игрового UI. Второе — кандидат для ручной проверки, но его содержимое и разрешение на ML-обучение пока не подтверждены.

### Сообщение автору на корейском

안녕하세요. Doomsday: Last Survivors용 비상업적 Android 보조 앱 DLSMate를 개발하고 있습니다. 2026년 10월 28일에 올리신 치료 프로그램 게시물의 첨부파일 중 `Screenshot_20261028_130449_Doomsday.png` 원본을 받을 수 있을까요?

게임 화면의 치료 UI를 인식하는 객체 탐지 모델을 연구하고 있어, 해당 게임 스크린샷을 크롭하고 바운딩 박스로 주석 처리한 뒤 머신러닝 학습 및 평가에 사용하는 명시적인 허락을 받고 싶습니다. 가능하시다면 원본 이미지 제공과 ML 학습 사용 허용 여부, 필요한 출처 표기 및 라이선스 조건을 알려 주세요. 허락을 받기 전에는 이미지를 데이터셋에 포함하지 않겠습니다.

감사합니다.

### English translation

Hello. I am developing DLSMate, a non-commercial Android assistant for Doomsday: Last Survivors. Could you share the original `Screenshot_20261028_130449_Doomsday.png` attachment from your October 28, 2026 post?

I am researching an object-detection model for the game's healing UI. I would like explicit permission to crop and annotate the game screenshot with bounding boxes and use it for machine-learning training and evaluation. Please let me know whether you can provide the original image, whether ML training is permitted, and what attribution or license conditions you require. I will not add the image to the dataset before receiving permission.

### IGG — current Hospital Auto-Heal screen

Google Play lists `help.doomsday.android@igg.com` as the game support contact and the v1.63.0 notes confirm Hospital Auto-Heal. The existing English permission request above can be sent to IGG to ask whether current in-game screenshots may be captured and used for non-commercial ML training. No email has been sent from this workflow.

## Status update — 2026-12-09

- Current v1.63.0 Hospital Auto-Heal feature confirmed in Google Play and Apple App Store release notes.
- Korean community post and original attachment filenames recorded as leads.
- A Korean-language permission request is prepared for the poster.
- No request has been sent, no permission has been granted, and no third-party image has been imported into the training set.

## Новый контакт — автор Doomsday Diary (yoko11), Япония

Источник: https://doomsday-diary.com/%E3%83%81%E3%83%A3%E3%83%97%E3%82%BF%E3%83%BC%E6%94%BB%E7%95%A511%EF%BC%88t2%E5%85%B5%E5%A3%AB%E3%81%AE%E8%A7%A3%E6%94%BE%E3%83%BB%E8%A8%93%E7%B7%B4%E3%83%BB%E3%82%A2%E3%83%83%E3%83%97%E3%82%B0/

На странице автора yoko11 есть оригинальные снимки интерфейса тренировки и улучшения отрядов, но найденные кадры показывают кавалерию/байкеров, а не стрелков. Также есть снимок дерева военных исследований с веткой Advance Sniper. Он полезен для навигации по нужной ветке, но не является примером кнопки улучшения стрелков.

### Запрос на японском

こんにちは。Doomsday: Last Survivors向けの非営利Android補助アプリ「DLSMate」を開発しています。2024年11月5日の「チャプター攻略11（T2兵士の解放・訓練・アップグレード）」の記事に掲載されている、ゲーム画面のスクリーンショットについてご相談があります。

画像を切り抜き、物体検出用のバウンディングボックスを付け、機械学習モデルの学習および評価に使用する許可をいただけますでしょうか。特に、次の画面があればご提供いただけると助かります。

1. 射撃兵／スナイパー部隊の訓練またはアップグレード画面（`war_shooter_up` の対象を確認できるもの）。
2. 病院で負傷兵を治療する画面、可能であれば現行バージョンの Hospital Auto-Heal 画面。

許可をいただける場合、画像の複製・切り抜き・注釈付け・ML学習／評価、および学習済みモデルの配布が可能かを、それぞれ明示していただけますでしょうか。必要なクレジット表記、ライセンス、利用条件にも従います。許可をいただく前に画像をデータセットへ追加することはありません。

ご検討ありがとうございます。

### Перевод на русский

Здравствуйте! Я разрабатываю некоммерческое Android-приложение-помощник DLSMate для Doomsday: Last Survivors. Хочу попросить разрешение на использование скриншотов из вашей статьи от 5 ноября 2024 года о тренировке и улучшении войск.

Нужно отдельное разрешение на копирование, обрезку, разметку рамками и использование изображений для обучения и оценки ML-модели, а также на распространение обученной модели. Особенно полезны оригинальные скриншоты улучшения стрелкового отряда/снайперов и актуального экрана лечения в госпитале с Hospital Auto-Heal. Мы укажем авторство и будем соблюдать ваши условия. До получения разрешения материалы не попадут в датасет.

**Статус:** запрос подготовлен; сообщение не отправлялось, разрешение не получено.


## Дополнительные авторы видео — DLS Aadi и ArmouRedGG

Найдены дополнительные ролики, которые могут содержать реальные кадры госпиталя:

- DLS Aadi — https://www.youtube.com/watch?v=d-_TEraLx7Q (2024-12-17), Android auto-heal; описание упоминает выбор раненых отрядов, запуск лечения и ввод количества.
- ArmouRedGG — https://www.youtube.com/watch?v=M20Hl1ZzMCY (2024-07-26), руководство по авто-лечению госпиталя.

### Короткое сообщение на английском

Hello! I am developing DLSMate, a non-commercial Android assistant for Doomsday: Last Survivors. I found your Hospital healing tutorial and would like to ask permission to use a few selected video frames or original screenshots for object-detection research.

May I extract selected frames, crop and annotate the game UI with bounding boxes, and use the annotated images to train and evaluate a model? Please also confirm whether distribution of a derived model is allowed, and specify the attribution and license conditions. I am particularly looking for the native Hospital Auto-Heal screen from the current game version 1.63.0. I will not use any frames before receiving your explicit permission.

Thank you!

**Статус:** запрос подготовлен; авторам не отправлялся, разрешения нет. Эти ролики предшествуют версии 1.63.0, поэтому даже при согласии автора они не заменят снимок нового Hospital Auto-Heal.
