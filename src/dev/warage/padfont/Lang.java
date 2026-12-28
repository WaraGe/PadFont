// SPDX-License-Identifier: GPL-3.0-only
// PadFont — pure-Java localization for six UI languages (ko, en, zh, ja, ru, th).
package dev.warage.padfont;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Central string table for PadFont's UI. No Android imports, so the whole lookup, locale matching
 * and stored-preference priority can be unit-tested on a desktop JVM.
 *
 * <p>Language rules:
 *
 * <ul>
 *   <li>A manual picker value stored in {@code SharedPreferences("ui").getString("lang")} always
 *       wins (one of {@code ko/en/zh/ja/ru/th}).
 *   <li>Missing, blank, {@code system} (auto) or unknown stored values follow the device locale.
 *   <li>Device locales map {@code ko}, {@code en}, {@code zh} (incl. zh-CN/zh-TW/zh-Hans/zh-Hant),
 *       {@code ja}, {@code ru} and {@code th} to their language; <b>every other locale falls back
 *       to English</b>.
 * </ul>
 */
public final class Lang {
  private Lang() {}

  public static final String KO = "ko";
  public static final String EN = "en";
  public static final String ZH = "zh";
  public static final String JA = "ja";
  public static final String RU = "ru";
  public static final String TH = "th";

  /** Picker value meaning "follow the device language". */
  public static final String AUTO = "system";

  /** SharedPreferences file and key holding the manual language selection. */
  public static final String PREFS = "ui";
  public static final String KEY = "lang";

  /** Supported language codes, in picker order. */
  public static final String[] CODES = {KO, EN, ZH, JA, RU, TH};

  /** Each language's own name, in the same order as {@link #CODES}. */
  public static final String[] NATIVE_NAMES = {"한국어", "English", "中文", "日本語", "Русский", "ไทย"};

  /** Fallback for unsupported device locales. */
  public static final String FALLBACK = EN;

  /** Active UI language. Defaults to Korean so desktop tests and pre-init calls stay Korean. */
  private static volatile String active = KO;

  /** Minimal SharedPreferences abstraction so the stored-selection priority is JVM-testable. */
  public interface Store {
    String read(String key, String fallback);

    void write(String key, String value);
  }

  private static final String[][] ROWS = {
      {"header_title", "시스템 폰트", "System font", "系统字体", "システムフォント", "Системный шрифт", "ฟอนต์ระบบ"},
      {"app_tagline", "임시 루팅(su)으로 시스템 폰트만 바꿔요. 훅 없음 · 권한은 업데이트용 2개뿐.", "Change only the system font with temporary root (su). No hooks · only two permissions for in-app updates.", "仅通过临时 root(su)更换系统字体。无钩子 · 仅 2 个应用内更新权限。", "一時 root(su) だけでシステムフォントを変更します。フックなし · 権限はアプリ内更新用の 2 個だけ。", "Меняет только системный шрифт через временный root (su). Без хуков · только два разрешения для обновлений в приложении.", "เปลี่ยนเฉพาะฟอนต์ระบบด้วยรูทชั่วคราว (su) ไม่มีฮุก · มีสิทธิ์เพียง 2 รายการสำหรับอัปเดตในแอป"},
      {"refresh", "다시 확인", "Check again", "重新检查", "再確認", "Проверить снова", "ตรวจสอบอีกครั้ง"},
      {"refresh_desc", "전체 상태 다시 확인", "Re-check all status", "重新检查全部状态", "全体の状態を再確認", "Повторно проверить всё состояние", "ตรวจสอบสถานะทั้งหมดอีกครั้ง"},
      {"soft_reboot", "소프트 리부팅", "Soft reboot", "软重启", "ソフトリブート", "Мягкая перезагрузка", "รีบูตแบบซอฟต์"},
      {"theme_to_light", "라이트 테마로 전환", "Switch to light theme", "切换到浅色主题", "ライトテーマに切り替え", "Переключить на светлую тему", "เปลี่ยนเป็นธีมสว่าง"},
      {"theme_to_dark", "다크 테마로 전환", "Switch to dark theme", "切换到深色主题", "ダークテーマに切り替え", "Переключить на тёмную тему", "เปลี่ยนเป็นธีมมืด"},
      {"busy_back_toast", "작업이 진행 중이에요. 끝날 때까지 기다려 주세요.", "An operation is in progress. Please wait until it finishes.", "操作正在进行中，请等待完成。", "処理中です。終わるまでお待ちください。", "Операция выполняется. Подождите, пока она завершится.", "กำลังดำเนินการอยู่ กรุณารอจนกว่าเสร็จ"},
      {"status_overline", "STATUS", "STATUS", "状态", "ステータス", "СТАТУС", "สถานะ"},
      {"status_title", "지금 상태", "Current status", "当前状态", "現在の状態", "Текущее состояние", "สถานะตอนนี้"},
      {"status_loading", "상태를 확인하는 중…", "Checking status…", "正在检查状态…", "状態を確認中…", "Проверка состояния…", "กำลังตรวจสอบสถานะ…"},
      {"last_error_title", "마지막 작업에서 문제가 있었어요", "The last operation had a problem", "上次操作出现问题", "前回の操作で問題が発生しました", "В прошлой операции возникла проблема", "การดำเนินการครั้งก่อนมีปัญหา"},
      {"status_read_failed", "상태 확인 실패", "Status check failed", "状态检查失败", "状態確認に失敗", "Не удалось проверить состояние", "ตรวจสอบสถานะไม่สำเร็จ"},
      {"font_overline", "FONT", "FONT", "字体", "フォント", "ШРИФТ", "ฟอนต์"},
      {"font_title", "폰트 선택", "Choose a font", "选择字体", "フォントを選択", "Выбор шрифта", "เลือกฟอนต์"},
      {"font_summary", "단일 .ttf / .otf · 최대 48MB · .ttc는 지원하지 않아요.", "Single .ttf / .otf · up to 48 MB · .ttc is not supported.", "单个 .ttf / .otf · 最大 48MB · 不支持 .ttc。", "単一の .ttf / .otf · 最大 48MB · .ttc は非対応です。", "Один файл .ttf / .otf · до 48 МБ · .ttc не поддерживается.", "ไฟล์เดียว .ttf / .otf · สูงสุด 48MB · ไม่รองรับ .ttc"},
      {"picked_font_fallback", "선택한 폰트", "Selected font", "所选字体", "選択したフォント", "Выбранный шрифт", "ฟอนต์ที่เลือก"},
      {"family_unknown", "패밀리 이름을 읽지 못했어요", "Could not read the family name", "无法读取字体家族名称", "ファミリー名を読み取れませんでした", "Не удалось прочитать имя семейства", "อ่านชื่อตระกูลฟอนต์ไม่ได้"},
      {"family_label", "패밀리 · %1$s", "Family · %1$s", "字体家族 · %1$s", "ファミリー · %1$s", "Семейство · %1$s", "ตระกูล · %1$s"},
      {"chip_korean_yes", "한글 지원", "Korean supported", "支持韩文", "韓国語対応", "Корейский поддерживается", "รองรับภาษาเกาหลี"},
      {"chip_korean_no", "한글 없음", "No Korean", "无韩文", "韓国語なし", "Нет корейского", "ไม่มีภาษาเกาหลี"},
      {"chip_latin_yes", "영문 지원", "Latin supported", "支持英文", "英語対応", "Латиница поддерживается", "รองรับภาษาอังกฤษ"},
      {"chip_latin_no", "영문 없음", "No Latin", "无英文", "英語なし", "Нет латиницы", "ไม่มีภาษาอังกฤษ"},
      {"preview_label", "미리보기", "Preview", "预览", "プレビュー", "Предпросмотр", "ตัวอย่าง"},
      {"preview_sample_1", "다람쥐 헌 쳇바퀴에 타고파", "The quick brown fox jumps over the lazy dog", "敏捷的棕色狐狸跳过懒狗", "いろはにほへと ちりぬるを", "Съешь же ещё этих мягких французских булок", "เป็นมนุษย์สุดประเสริฐเลิศคุณค่า"},
      {"preview_sample_2", "가나다라마바사 아자차카타파하", "Sphinx of black quartz, judge my vow", "天地玄黄 宇宙洪荒", "わかよたれそ つねならむ", "В чащах юга жил бы цитрус? Да, но фальшивый экземпляр!", "ก ข ฃ ค ฅ ฆ ง จ ฉ ช ซ ฌ ญ ฎ ฏ ฐ"},
      {"axes_var_wght_ital", "가변 · wght, ital", "Variable · wght, ital", "可变 · wght, ital", "可変 · wght, ital", "Вариативный · wght, ital", "ผันแปร · wght, ital"},
      {"axes_var_wght", "가변 · wght", "Variable · wght", "可变 · wght", "可変 · wght", "Вариативный · wght", "ผันแปร · wght"},
      {"axes_var_ital", "가변 · ital", "Variable · ital", "可变 · ital", "可変 · ital", "Вариативный · ital", "ผันแปร · ital"},
      {"axes_static", "정적", "Static", "静态", "静的", "Статичный", "คงที่"},
      {"size_kb", "%.0f KB", "%.0f KB", "%.0f KB", "%.0f KB", "%.0f КБ", "%.0f KB"},
      {"size_mb", "%.1f MB", "%.1f MB", "%.1f MB", "%.1f MB", "%.1f МБ", "%.1f MB"},
      {"preview_failed_title", "미리보기를 표시하지 못했어요", "Could not show the preview", "无法显示预览", "プレビューを表示できませんでした", "Не удалось показать предпросмотр", "แสดงตัวอย่างไม่ได้"},
      {"preview_failed_text", "시스템 폰트 엔진이 이 파일을 읽지 못했습니다. 적용은 시도할 수 있지만 권장하지 않아요.", "The system font engine could not read this file. You can still try to apply it, but it is not recommended.", "系统字体引擎无法读取此文件。仍可尝试应用，但不建议。", "システムのフォントエンジンがこのファイルを読み取れませんでした。適用は試せますが推奨しません。", "Системный движок шрифтов не смог прочитать этот файл. Применить его можно попробовать, но это не рекомендуется.", "เอนจินฟอนต์ของระบบอ่านไฟล์นี้ไม่ได้ ลองใช้ได้แต่ไม่แนะนำ"},
      {"no_font_picked", "아직 선택한 폰트가 없어요. 아래에서 파일을 고르세요.", "No font selected yet. Choose a file below.", "尚未选择字体。请在下方选择文件。", "まだフォントが選択されていません。下からファイルを選んでください。", "Шрифт ещё не выбран. Выберите файл ниже.", "ยังไม่ได้เลือกฟอนต์ กรุณาเลือกไฟล์ด้านล่าง"},
      {"file_unusable_title", "이 파일은 쓸 수 없어요", "This file cannot be used", "无法使用此文件", "このファイルは使えません", "Этот файл нельзя использовать", "ใช้ไฟล์นี้ไม่ได้"},
      {"pick_font", "폰트 파일 선택 (.ttf / .otf)", "Choose a font file (.ttf / .otf)", "选择字体文件 (.ttf / .otf)", "フォントファイルを選択 (.ttf / .otf)", "Выбрать файл шрифта (.ttf / .otf)", "เลือกไฟล์ฟอนต์ (.ttf / .otf)"},
      {"pick_other_font", "다른 폰트 선택", "Choose another font", "选择其他字体", "別のフォントを選択", "Выбрать другой шрифт", "เลือกฟอนต์อื่น"},
      {"pick_open_failed", "파일 선택 화면을 열 수 없어요: %1$s", "Could not open the file picker: %1$s", "无法打开文件选择界面：%1$s", "ファイル選択画面を開けませんでした: %1$s", "Не удалось открыть выбор файла: %1$s", "เปิดหน้าจอเลือกไฟล์ไม่ได้: %1$s"},
      {"scope_overline", "SCOPE", "SCOPE", "范围", "範囲", "ОБЛАСТЬ", "ขอบเขต"},
      {"scope_title", "적용 범위", "Apply scope", "应用范围", "適用範囲", "Область применения", "ขอบเขตการใช้งาน"},
      {"scope_all", "한글 + 영문", "Korean + English", "韩文 + 英文", "韓国語 + 英語", "Корейский + английский", "เกาหลี + อังกฤษ"},
      {"scope_korean", "한글만", "Korean only", "仅韩文", "韓国語のみ", "Только корейский", "เกาหลีเท่านั้น"},
      {"scope_latin", "영문만", "English only", "仅英文", "英語のみ", "Только английский", "อังกฤษเท่านั้น"},
      {"scope_desc_all", "한글과 영문·숫자 모두 선택한 폰트로 바꿔요.", "Replace Korean, English letters and digits with the chosen font.", "将韩文、英文和数字全部替换为所选字体。", "韓国語・英語・数字をすべて選択したフォントに置き換えます。", "Заменяет корейский, английские буквы и цифры выбранным шрифтом.", "เปลี่ยนทั้งภาษาเกาหลี ภาษาอังกฤษ และตัวเลขเป็นฟอนต์ที่เลือก"},
      {"scope_desc_korean", "한글 글자만 선택한 폰트로 바꾸고, 영문·숫자는 순정(로보토)을 유지해요.", "Replace Korean text only with the chosen font and keep the stock font (Roboto) for English letters and digits.", "仅将韩文替换为所选字体，英文和数字保留原厂字体（Roboto）。", "韓国語の文字だけを選択したフォントに置き換え、英語・数字は純正（Roboto）のままにします。", "Заменяет только корейский текст выбранным шрифтом, а английские буквы и цифры оставляет стандартным (Roboto).", "เปลี่ยนเฉพาะข้อความภาษาเกาหลีเป็นฟอนต์ที่เลือก ส่วนภาษาอังกฤษและตัวเลขคงฟอนต์เดิม (Roboto)"},
      {"scope_desc_latin", "영문·숫자만 선택한 폰트로 바꾸고, 한글은 순정(노토 산스 CJK)을 유지해요.", "Replace English letters and digits only with the chosen font and keep the stock Korean font (Noto Sans CJK).", "仅将英文和数字替换为所选字体，韩文保留原厂字体（Noto Sans CJK）。", "英語・数字だけを選択したフォントに置き換え、韓国語は純正（Noto Sans CJK）のままにします。", "Заменяет только английские буквы и цифры выбранным шрифтом, а корейский оставляет стандартным (Noto Sans CJK).", "เปลี่ยนเฉพาะภาษาอังกฤษและตัวเลขเป็นฟอนต์ที่เลือก ส่วนภาษาเกาหลีคงฟอนต์เดิม (Noto Sans CJK)"},
      {"scope_incompatible_title", "이 조합으로는 적용할 수 없어요", "This combination cannot be applied", "无法用此组合应用", "この組み合わせでは適用できません", "Такую комбинацию применить нельзя", "ไม่สามารถใช้งานชุดนี้ได้"},
      {"apply_overline", "APPLY", "APPLY", "执行", "実行", "ЗАПУСК", "ดำเนินการ"},
      {"apply_title", "실행", "Actions", "执行", "実行", "Действия", "การทำงาน"},
      {"done_title", "완료", "Done", "完成", "完了", "Готово", "เสร็จสิ้น"},
      {"problem_title", "문제가 생겼어요", "Something went wrong", "出现问题", "問題が発生しました", "Возникла проблема", "เกิดปัญหา"},
      {"apply_font", "폰트 적용", "Apply font", "应用字体", "フォントを適用", "Применить шрифт", "ใช้ฟอนต์"},
      {"restore_stock", "순정 복구", "Restore stock", "恢复原厂字体", "純正に復元", "Восстановить стандартный", "คืนค่าเป็นแบบเดิม"},
      {"reapply_saved", "저장된 폰트 재적용", "Reapply saved font", "重新应用已保存字体", "保存済みフォントを再適用", "Применить сохранённый шрифт снова", "ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง"},
      {"reapply_caption", "재부팅으로 풀린 임시 마운트를 저장된 폰트로 다시 채워요.", "Refill the temporary mount lost after a reboot with the saved font.", "用已保存的字体重新挂载因重启而丢失的临时挂载。", "再起動で解除された一時マウントを保存済みフォントで埋め直します。", "Повторно заполняет временное монтирование, сброшенное перезагрузкой, сохранённым шрифтом.", "เติมการเมานต์ชั่วคราวที่หลุดหลังรีบูตด้วยฟอนต์ที่บันทึกไว้"},
      {"blocked_checking_status", "상태를 확인하는 중…", "Checking status…", "正在检查状态…", "状態を確認中…", "Проверка состояния…", "กำลังตรวจสอบสถานะ…"},
      {"blocked_checking_item", "확인 중… 끝나면 적용할 수 있어요.", "Checking… You can apply when it finishes.", "检查中… 完成后即可应用。", "確認中… 終わると適用できます。", "Проверка… После завершения можно применить.", "กำลังตรวจสอบ… เมื่อเสร็จแล้วจึงใช้งานได้"},
      {"blocked_no_root", "임시 루팅(su)을 연결하면 적용할 수 있어요.", "Connect temporary root (su) to apply.", "连接临时 root(su) 后即可应用。", "一時 root(su) を接続すると適用できます。", "Подключите временный root (su), чтобы применить.", "เชื่อมต่อรูทชั่วคราว (su) แล้วจึงใช้งานได้"},
      {"blocked_no_nsenter", "nsenter가 없어 적용할 수 없어요.", "Cannot apply because nsenter is missing.", "缺少 nsenter，无法应用。", "nsenter がないため適用できません。", "Применить нельзя: нет nsenter.", "ใช้งานไม่ได้เพราะไม่มี nsenter"},
      {"blocked_no_font", "폰트를 선택하면 적용할 수 있어요.", "Choose a font to apply.", "选择字体后即可应用。", "フォントを選択すると適用できます。", "Выберите шрифт, чтобы применить.", "เลือกฟอนต์แล้วจึงใช้งานได้"},
      {"blocked_incompatible", "선택한 적용 범위와 폰트가 맞지 않아 적용 버튼이 잠겨 있어요.", "The apply button is locked because the chosen scope does not match the font.", "所选应用范围与字体不匹配，应用按钮已锁定。", "選択した適用範囲とフォントが合わないため、適用ボタンがロックされています。", "Кнопка применения заблокирована: выбранная область не подходит шрифту.", "ปุ่มใช้งานถูกล็อกเพราะขอบเขตที่เลือกไม่ตรงกับฟอนต์"},
      {"icon_overline", "ICON", "ICON", "图标", "アイコン", "ИКОНКА", "ไอคอน"},
      {"icon_title", "앱 아이콘", "App icon", "应用图标", "アプリアイコン", "Значок приложения", "ไอคอนแอป"},
      {"icon_summary", "런처와 앱 안 로고(상단 헤더)에 표시할 아이콘을 골라요. 누르면 바로 바뀝니다.", "Pick the icon shown in the launcher and inside the app (top header). Tap one to switch right away.", "选择显示在启动器和应用内（顶部标题栏）的图标。点按后立即更换。", "ランチャーとアプリ内（上部ヘッダー）に表示するアイコンを選びます。タップするとすぐに切り替わります。", "Выберите значок для лаунчера и внутри приложения (верхний заголовок). Нажатие сразу переключает его.", "เลือกไอคอนที่จะแสดงในตัวเรียกแอปและในแอป (ส่วนหัวด้านบน) แตะแล้วเปลี่ยนทันที"},
      {"icon_selected_suffix", ", 선택됨", ", selected", ", 已选择", ", 選択済み", ", выбрано", ", เลือกแล้ว"},
      {"icon_choose_suffix", ", 아이콘으로 선택", ", choose as icon", ", 选为图标", ", アイコンとして選択", ", выбрать как значок", ", เลือกเป็นไอคอน"},
      {"icon_label_suffix", "%1$s 아이콘", "%1$s icon", "%1$s 图标", "%1$s アイコン", "Значок %1$s", "ไอคอน %1$s"},
      {"icon_selected_desc", "선택됨", "Selected", "已选择", "選択済み", "Выбрано", "เลือกแล้ว"},
      {"icon_failed_title", "아이콘을 바꾸지 못했어요", "Could not change the icon", "无法更换图标", "アイコンを変更できませんでした", "Не удалось сменить значок", "เปลี่ยนไอคอนไม่ได้"},
      {"icon_launcher_delay", "일부 런처는 아이콘 반영까지 몇 초 걸릴 수 있어요.", "Some launchers may take a few seconds to show the new icon.", "部分启动器可能需要几秒钟才能显示新图标。", "一部のランチャーではアイコンの反映に数秒かかることがあります。", "Некоторые лаунчеры могут показывать новый значок с задержкой в несколько секунд.", "ตัวเรียกแอปบางตัวอาจใช้เวลาสองสามวินาทีกว่าจะแสดงไอคอนใหม่"},
      {"icon_switched_toast", "%1$s 아이콘으로 바꿨어요. 일부 런처는 반영까지 몇 초 걸릴 수 있어요.", "Switched to the %1$s icon. Some launchers may take a few seconds to update.", "已更换为%1$s图标。部分启动器可能需要几秒钟才能更新。", "%1$s アイコンに切り替えました。一部のランチャーは反映まで数秒かかることがあります。", "Значок изменён на «%1$s». Некоторые лаунчеры обновляются несколько секунд.", "เปลี่ยนเป็นไอคอน %1$s แล้ว ตัวเรียกแอปบางตัวอาจใช้เวลาสองสามวินาทีในการอัปเดต"},
      {"icon_amber", "앰버", "Amber", "琥珀", "アンバー", "Янтарный", "แอมเบอร์"},
      {"icon_cobalt", "코발트", "Cobalt", "钴蓝", "コバルト", "Кобальт", "โคบอลต์"},
      {"icon_sage", "세이지", "Sage", "鼠尾草绿", "セージ", "Шалфей", "เสจ"},
      {"icon_titanium", "티타늄", "Titanium", "钛银", "チタン", "Титан", "ไทเทเนียม"},
      {"icon_burgundy", "버건디", "Burgundy", "酒红", "バーガンディ", "Бургунди", "เบอร์กันดี"},
      {"lang_overline", "LANGUAGE", "LANGUAGE", "语言", "言語", "ЯЗЫК", "ภาษา"},
      {"lang_title", "언어", "Language", "语言", "言語", "Язык", "ภาษา"},
      {"lang_summary", "앱에 표시할 언어를 골라요. 기기 언어를 따르거나 직접 고를 수 있어요.", "Choose the language for the app. Follow the device language or pick one yourself.", "选择应用显示语言。可跟随设备语言或自行选择。", "アプリの表示言語を選びます。端末の言語に従うか、自分で選べます。", "Выберите язык приложения. Можно следовать языку устройства или выбрать вручную.", "เลือกภาษาที่จะแสดงในแอป ใช้ตามภาษาของอุปกรณ์หรือเลือกเองก็ได้"},
      {"lang_auto", "자동 (기기 언어)", "Auto (device language)", "自动（设备语言）", "自動（端末の言語）", "Авто (язык устройства)", "อัตโนมัติ (ภาษาของอุปกรณ์)"},
      {"guide_overline", "GUIDE", "GUIDE", "指南", "ガイド", "ИНСТРУКЦИЯ", "คำแนะนำ"},
      {"guide_title", "사용 설명서", "User guide", "使用说明", "ユーザーガイド", "Руководство пользователя", "คู่มือการใช้งาน"},
      {"guide_step1", "1  Shark-en v2.6.1로 임시 루팅(KernelSU v3.3.1)하고, PadFont의 su 요청을 허용하세요.", "1  Get temporary root with Shark-en v2.6.1 (KernelSU v3.3.1) and allow PadFont's su request.", "1  用 Shark-en v2.6.1 获取临时 root（KernelSU v3.3.1），并允许 PadFont 的 su 请求。", "1  Shark-en v2.6.1 で一時 root（KernelSU v3.3.1）し、PadFont の su リクエストを許可します。", "1  Получите временный root через Shark-en v2.6.1 (KernelSU v3.3.1) и разрешите su-запрос PadFont.", "1  รูทชั่วคราวด้วย Shark-en v2.6.1 (KernelSU v3.3.1) แล้วอนุญาตคำขอ su ของ PadFont"},
      {"guide_step2", "2  폰트를 고르고 적용 범위를 선택한 뒤 [폰트 적용]을 누르세요.", "2  Choose a font, pick the scope, then tap [Apply font].", "2  选择字体和应用范围，然后点按 [应用字体]。", "2  フォントを選び、適用範囲を選択して [フォントを適用] を押します。", "2  Выберите шрифт и область, затем нажмите [Применить шрифт].", "2  เลือกฟอนต์ เลือกขอบเขต แล้วแตะ [ใช้ฟอนต์]"},
      {"guide_step3", "3  [소프트 리부팅]을 누르면 10~20초 뒤 시스템 전체에 적용됩니다.", "3  Tap [Soft reboot] and it applies system-wide after 10–20 seconds.", "3  点按 [软重启]，10~20 秒后应用到整个系统。", "3  [ソフトリブート] を押すと 10〜20 秒後にシステム全体に反映されます。", "3  Нажмите [Мягкая перезагрузка] — изменения применятся ко всей системе через 10–20 секунд.", "3  แตะ [รีบูตแบบซอฟต์] แล้วจะใช้ทั่วทั้งระบบใน 10–20 วินาที"},
      {"guide_warn_title", "일반 재부팅은 쓰지 마세요", "Do not use a normal reboot", "请勿使用普通重启", "通常の再起動は使わないでください", "Не используйте обычную перезагрузку", "อย่าใช้การรีบูตปกติ"},
      {"guide_warn_text", "일반 재부팅(전원 껐다 켜기)은 임시 루팅이 풀리며 폰트도 순정으로 돌아가요. 폰트 적용에는 반드시 소프트 리부팅만 사용하세요. 다시 임시 루팅한 뒤 [저장된 폰트 재적용]을 누르면 됩니다.", "A normal reboot (power off and on) clears temporary root and restores the stock font. Always use soft reboot after applying a font. If that happens, re-root temporarily and tap [Reapply saved font].", "普通重启（关机再开机）会清除临时 root，字体会恢复为原厂。应用字体时请务必只使用软重启。重新临时 root 后点按 [重新应用已保存字体] 即可。", "通常の再起動（電源オフ→オン）は一時 root が解除され、フォントも純正に戻ります。フォント適用には必ずソフトリブートだけを使ってください。もう一度一時 root してから [保存済みフォントを再適用] を押せば戻せます。", "Обычная перезагрузка (выключение и включение) сбрасывает временный root и возвращает стандартный шрифт. Для применения шрифта используйте только мягкую перезагрузку. Если это случилось, снова получите временный root и нажмите [Применить сохранённый шрифт снова].", "การรีบูตปกติ (ปิดแล้วเปิดใหม่) จะยกเลิกรูทชั่วคราวและคืนฟอนต์เป็นแบบเดิม หลังใช้ฟอนต์ให้ใช้รีบูตแบบซอฟต์เท่านั้น ถ้าพลาด ให้รูทชั่วคราวอีกครั้งแล้วแตะ [ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง]"},
      {"guide_more", "알아두면 좋은 점", "Good to know", "补充说明", "知っておくと便利なこと", "Полезно знать", "สิ่งที่ควรทราบ"},
      {"guide_note1", "• /system 파티션은 수정하지 않아요(임시 bind 마운트). 완전 재부팅하면 항상 순정으로 돌아갑니다.", "• The /system partition is never modified (temporary bind mount). A full reboot always returns to stock.", "• 不会修改 /system 分区（临时 bind 挂载）。完整重启后总会恢复原厂。", "• /system パーティションは変更しません（一時 bind マウント）。完全再起動すれば常に純正に戻ります。", "• Раздел /system не изменяется (временное bind-монтирование). Полная перезагрузка всегда возвращает стандартный шрифт.", "• ไม่แก้ไขพาร์ทิชัน /system (เมานต์ bind ชั่วคราว) รีบูตเต็มรูปแบบจะกลับเป็นค่าเดิมเสมอ"},
      {"guide_note2", "• 작업 파일은 /data/adb/padfont/ 에만 저장되고 Ember(/data/adb/oppopilot/)와 섞이지 않아요.", "• Work files are stored only in /data/adb/padfont/ and never mix with Ember (/data/adb/oppopilot/).", "• 工作文件只保存在 /data/adb/padfont/，不会与 Ember（/data/adb/oppopilot/）混在一起。", "• 作業ファイルは /data/adb/padfont/ にのみ保存され、Ember（/data/adb/oppopilot/）とは混ざりません。", "• Рабочие файлы хранятся только в /data/adb/padfont/ и не смешиваются с Ember (/data/adb/oppopilot/).", "• ไฟล์ทำงานเก็บไว้ที่ /data/adb/padfont/ เท่านั้น ไม่ปนกับ Ember (/data/adb/oppopilot/)"},
      {"guide_note3", "• Google Play·Chrome·Gmail 등은 자체 다운로드 폰트(FontsProvider)를 써서 앱 안 글자는 그대로일 수 있어요.", "• Google Play, Chrome, Gmail and similar apps use their own downloadable fonts (FontsProvider), so text inside them may stay unchanged.", "• Google Play、Chrome、Gmail 等使用自带的下载字体（FontsProvider），这些应用内的文字可能保持不变。", "• Google Play・Chrome・Gmail などは独自のダウンロードフォント（FontsProvider）を使うため、アプリ内の文字はそのままのことがあります。", "• Google Play, Chrome, Gmail и подобные приложения используют собственные загружаемые шрифты (FontsProvider), поэтому текст внутри них может не измениться.", "• Google Play, Chrome, Gmail ฯลฯ ใช้ฟอนต์ที่ดาวน์โหลดเอง (FontsProvider) ข้อความในแอปเหล่านั้นอาจไม่เปลี่ยน"},
      {"guide_note4", "• 영문 대상: Roboto-Regular · RobotoStatic-Regular · SysSans-En-Regular, 기기에 있을 때만 OPSans-En-Regular · SysFont-Regular.", "• Latin targets: Roboto-Regular · RobotoStatic-Regular · SysSans-En-Regular, plus OPSans-En-Regular · SysFont-Regular only when present on the device.", "• 英文目标：Roboto-Regular · RobotoStatic-Regular · SysSans-En-Regular，仅当设备存在时包含 OPSans-En-Regular · SysFont-Regular。", "• 英語の対象: Roboto-Regular · RobotoStatic-Regular · SysSans-En-Regular、端末にある場合のみ OPSans-En-Regular · SysFont-Regular。", "• Цели для латиницы: Roboto-Regular · RobotoStatic-Regular · SysSans-En-Regular, а OPSans-En-Regular · SysFont-Regular — только если они есть на устройстве.", "• เป้าหมายภาษาอังกฤษ: Roboto-Regular · RobotoStatic-Regular · SysSans-En-Regular และ OPSans-En-Regular · SysFont-Regular เฉพาะเมื่อมีในเครื่อง"},
      {"guide_note5", "• 적용이 꼬여도 완전 재부팅 한 번이면 항상 순정으로 돌아옵니다.", "• Even if applying goes wrong, one full reboot always brings back the stock font.", "• 即使应用出错，完整重启一次总能恢复原厂。", "• 適用がおかしくなっても、完全再起動を一度すれば必ず純正に戻ります。", "• Даже если что-то пошло не так, одна полная перезагрузка всегда вернёт стандартный шрифт.", "• แม้การใช้งานจะผิดพลาด รีบูตเต็มรูปแบบหนึ่งครั้งก็กลับเป็นค่าเดิมเสมอ"},
      {"guide_summary", "처음 쓰는 분도 위에서부터 순서대로 따라 하면 돼요.", "First-time users can simply follow along from the top.", "初次使用的人只要从上往下照着做即可。", "初めての方も上から順にそのまま進めれば大丈夫です。", "Новичкам достаточно просто идти по шагам сверху вниз.", "มือใหม่ก็ทำตามจากบนลงล่างได้เลย"},
      {"guide_diff_title", "한눈에 보기 · Ember와의 차이", "At a glance · how it differs from Ember", "一览 · 与 Ember 的区别", "ひと目でわかる · Ember との違い", "Коротко · чем отличается от Ember", "ภาพรวม · ต่างจาก Ember อย่างไร"},
      {"guide_diff_text", "PadFont는 Zygisk Next · Vector · Ember 훅 없이 su(KernelSU)만으로 시스템 폰트를 바꿔요. 훨씬 가볍고 훅 관련 크래시가 없어요. 대신 완전 재부팅하면 임시 루팅과 폰트가 풀리므로, 다시 Shark-en → KernelSU → PadFont 순서로 적용하면 돼요(설치한 앱과 설정은 그대로 남아 있어요).", "PadFont changes the system font with su (KernelSU) alone — no Zygisk Next, Vector or Ember hooks. It is much lighter and avoids hook-related crashes. A full reboot clears temporary root and the font, so just apply again in the order Shark-en → KernelSU → PadFont; installed apps and settings stay.", "PadFont 不需要 Zygisk Next、Vector 或 Ember 钩子，只用 su（KernelSU）更换系统字体。更轻量，也没有钩子相关的崩溃。但完全重启后临时 root 和字体会失效，按 Shark-en → KernelSU → PadFont 的顺序重新应用即可（已安装的应用和设置都会保留）。", "PadFont は Zygisk Next・Vector・Ember フックなしで、su（KernelSU）だけでシステムフォントを変更します。ずっと軽く、フック関連のクラッシュもありません。ただし完全再起動すると一時 root とフォントが解除されるので、Shark-en → KernelSU → PadFont の順でもう一度適用してください（インストールしたアプリと設定はそのまま残ります）。", "PadFont меняет системный шрифт только через su (KernelSU) — без Zygisk Next, Vector и хуков Ember. Он гораздо легче и не вызывает крашей, связанных с хуками. После полной перезагрузки временный root и шрифт сбрасываются: просто примените снова по порядку Shark-en → KernelSU → PadFont (установленные приложения и настройки сохраняются).", "PadFont เปลี่ยนฟอนต์ระบบด้วย su (KernelSU) อย่างเดียว โดยไม่ต้องใช้ Zygisk Next · Vector หรือฮุกของ Ember เบากว่ามากและไม่มีแครชจากฮุก แต่ถ้ารีบูตเต็มรูปแบบ รูทชั่วคราวและฟอนต์จะหลุด แค่ทำตามลำดับ Shark-en → KernelSU → PadFont อีกครั้ง (แอปและค่าที่ตั้งไว้ยังอยู่ครบ)"},
      {"guide_req_title", "준비물 바로가기 (누르면 브라우저로 열려요)", "Prepare items — tap to open in the browser", "所需文件快捷入口（点按后用浏览器打开）", "準備するものへのショートカット（タップでブラウザが開きます）", "Перейти к необходимым файлам (открывается в браузере)", "ทางลัดไปยังสิ่งที่ต้องเตรียม (แตะแล้วเปิดในเบราว์เซอร์)"},
      {"guide_link_shizuku_play", "Shizuku (Play 스토어)", "Shizuku (Play Store)", "Shizuku (Play 商店)", "Shizuku (Play ストア)", "Shizuku (Play Маркет)", "Shizuku (Play สโตร์)"},
      {"guide_link_shizuku_github", "Shizuku (GitHub 최신)", "Shizuku (GitHub latest)", "Shizuku (GitHub 最新)", "Shizuku (GitHub 最新)", "Shizuku (GitHub, последняя)", "Shizuku (GitHub ล่าสุด)"},
      {"guide_link_kernelsu", "KernelSU v3.3.1 (꼭 이 버전)", "KernelSU v3.3.1 (use exactly this)", "KernelSU v3.3.1（必须这个版本）", "KernelSU v3.3.1（必ずこのバージョン）", "KernelSU v3.3.1 (строго эта версия)", "KernelSU v3.3.1 (ต้องใช้เวอร์ชันนี้)"},
      {"guide_link_shark", "Shark-en v2.6.1 (임시 루팅)", "Shark-en v2.6.1 (temporary root)", "Shark-en v2.6.1（临时 root）", "Shark-en v2.6.1（一時 root）", "Shark-en v2.6.1 (временный root)", "Shark-en v2.6.1 (รูทชั่วคราว)"},
      {"guide_link_padcts", "PadCTS 최신 (짝꿍 앱)", "PadCTS latest (companion app)", "PadCTS 最新（配套应用）", "PadCTS 最新（相棒アプリ）", "PadCTS, последняя (парное приложение)", "PadCTS ล่าสุด (แอปคู่หู)"},
      {"guide_link_padfont", "PadFont 최신 릴리스", "PadFont latest release", "PadFont 最新发布", "PadFont 最新リリース", "PadFont, последний релиз", "PadFont รีลีสล่าสุด"},
      {"guide_link_dc", "디시 원문 가이드", "Original DCInside guide", "DCInside 原帖指南", "DCInside 原文ガイド", "Оригинальное руководство DCInside", "คู่มือต้นฉบับบน DCInside"},
      {"guide_link_readme", "GitHub README", "GitHub README", "GitHub README", "GitHub README", "GitHub README", "GitHub README"},
      {"guide_link_copied", "브라우저를 열 수 없어서 링크를 복사했어요. 브라우저에 붙여넣어 여세요.", "Could not open a browser, so the link was copied. Paste it into your browser to open it.", "无法打开浏览器，已复制链接。请粘贴到浏览器中打开。", "ブラウザを開けなかったため、リンクをコピーしました。ブラウザに貼り付けて開いてください。", "Не удалось открыть браузер, поэтому ссылка скопирована. Вставьте её в браузер, чтобы открыть.", "เปิดเบราว์เซอร์ไม่ได้ จึงคัดลอกลิงก์ไว้แล้ว วางในเบราว์เซอร์เพื่อเปิด"},
      {"guide_perm_note", "PadFont의 권한은 INTERNET과 REQUEST_INSTALL_PACKAGES 2개뿐이에요. 둘 다 GitHub 정식 릴리스의 앱 내 업데이트 확인·다운로드·설치에만 쓰고, 준비물 버튼은 브라우저로 공식 페이지를 열기만 해요. 훅은 0개예요.", "PadFont requests only two permissions: INTERNET and REQUEST_INSTALL_PACKAGES. Both are used only for the in-app update check, download and install from official GitHub releases; the prepare buttons just open the official pages in your browser. Zero hooks.", "PadFont 只有两个权限：INTERNET 和 REQUEST_INSTALL_PACKAGES。两者仅用于从 GitHub 正式版本检查、下载和安装应用内更新；准备按钮只会在浏览器中打开官方页面。钩子为 0。", "PadFont の権限は INTERNET と REQUEST_INSTALL_PACKAGES の 2 つだけです。どちらも GitHub 公式リリースからのアプリ内アップデート確認・ダウンロード・インストールにのみ使い、準備ボタンはブラウザで公式ページを開くだけです。フックは 0 です。", "У PadFont всего два разрешения: INTERNET и REQUEST_INSTALL_PACKAGES. Они нужны только для проверки, загрузки и установки обновлений из официальных релизов GitHub в самом приложении; кнопки подготовки лишь открывают официальные страницы в браузере. Хуков нет.", "PadFont มีสิทธิ์เพียง 2 รายการคือ INTERNET และ REQUEST_INSTALL_PACKAGES ใช้เฉพาะการตรวจสอบ ดาวน์โหลด และติดตั้งอัปเดตในแอปจากรีลีสทางการบน GitHub ส่วนปุ่มเตรียมของจะเปิดหน้าทางการในเบราว์เซอร์เท่านั้น ไม่มีฮุก"},
      {"guide_steps_title", "단계별 따라 하기", "Step-by-step guide", "分步操作", "ステップごとの手順", "Пошаговая инструкция", "ขั้นตอนทีละขั้น"},
      {"guide_step1_title", "1. 개발자 옵션 · USB(또는 무선) 디버깅 켜기", "1. Developer options · turn on USB (or wireless) debugging", "1. 打开开发者选项 · USB（或无线）调试", "1. 開発者オプション・USB（またはワイヤレス）デバッグを有効にする", "1. Включите меню разработчика и отладку по USB (или по Wi-Fi)", "1. เปิดตัวเลือกนักพัฒนา · การดีบัก USB (หรือไร้สาย)"},
      {"guide_step1_body", "설정 → 휴대전화 정보 → 빌드 번호를 7번 탭하면 개발자 옵션이 열려요. 개발자 옵션에서 USB 디버깅을 켜고, PC에 케이블로 연결하거나 같은 Wi-Fi에서 무선 디버깅을 켜세요. (PC 원클릭 설치를 쓸 때 꼭 필요해요.)", "Settings → About device → tap Build number 7 times to unlock Developer options. In Developer options turn on USB debugging, then connect the tablet to the PC with a cable or turn on Wireless debugging on the same Wi-Fi. (Required for the PC one-click setup.)", "设置 → 关于设备 → 连续点按版本号 7 次即可打开开发者选项。在开发者选项中开启 USB 调试，然后用数据线连接电脑，或在同一 Wi-Fi 下开启无线调试。（使用电脑一键安装时必须开启。）", "設定 → デバイス情報 → ビルド番号を 7 回タップすると開発者オプションが現れます。開発者オプションで USB デバッグをオンにし、PC とケーブルで接続するか同じ Wi-Fi でワイヤレスデバッグをオンにしてください。（PC の一括インストールを使う場合に必須です。）", "Настройки → О устройстве → нажмите «Номер сборки» 7 раз, чтобы открыть «Для разработчиков». Включите «Отладка по USB» и подключите планшет к ПК кабелем или включите «Отладку по Wi-Fi» в той же сети. (Нужно для автоматической установки с ПК.)", "การตั้งค่า → เกี่ยวกับอุปกรณ์ → แตะหมายเลขบิลด์ 7 ครั้งเพื่อเปิดตัวเลือกนักพัฒนา จากนั้นเปิดการดีบัก USB แล้วเชื่อมต่อแท็บเล็ตกับคอมพิวเตอร์ด้วยสาย หรือเปิดการดีบักไร้สายบน Wi-Fi เดียวกัน (จำเป็นเมื่อใช้การติดตั้งอัตโนมัติจากคอมพิวเตอร์)"},
      {"guide_step2_title", "2. Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1 설치", "2. Install Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1", "2. 安装 Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1", "2. Shizuku・KernelSU v3.3.1・Shark-en v2.6.1 をインストール", "2. Установите Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1", "2. ติดตั้ง Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1"},
      {"guide_step2_body", "위 준비물 버튼으로 받거나, PC 원클릭 설치를 쓰면 자동으로 받아 설치돼요. ColorOS 보안 경고(출처를 알 수 없는 앱 등)나 슬라이드 인증이 뜨면 허용하며 진행하면 돼요. KernelSU는 반드시 v3.3.1을 쓰세요.", "Download them with the buttons above, or let the PC one-click setup install them for you. If ColorOS security warnings (unknown sources) or a slide verification appear, just allow and continue. Use KernelSU v3.3.1 only.", "用上面的快捷按钮下载，或使用电脑一键安装自动完成。出现 ColorOS 安全警告（未知来源等）或滑动验证时，允许并继续即可。KernelSU 请务必使用 v3.3.1。", "上の準備ボタンから入手するか、PC の一括インストールを使えば自動でダウンロード・インストールされます。ColorOS のセキュリティ警告（提供元不明のアプリなど）やスライド認証が出たら許可して進めてください。KernelSU は必ず v3.3.1 を使ってください。", "Скачайте кнопками выше или доверьте установку скрипту для ПК. Предупреждения безопасности ColorOS (неизвестный источник) и проверку свайпом просто разрешите. KernelSU используйте строго v3.3.1.", "ดาวน์โหลดจากปุ่มด้านบน หรือใช้การติดตั้งอัตโนมัติจากคอมพิวเตอร์ก็ได้ ถ้ามีคำเตือนความปลอดภัยของ ColorOS (แหล่งที่มาไม่รู้จัก ฯลฯ) หรือการยืนยันแบบเลื่อน ก็กดอนุญาตแล้วทำต่อ และต้องใช้ KernelSU v3.3.1 เท่านั้น"},
      {"guide_step3_title", "3. Shizuku 실행 + Shark-en [One-click root]", "3. Start Shizuku + Shark-en [One-click root]", "3. 启动 Shizuku + Shark-en [One-click root]", "3. Shizuku を起動 + Shark-en [One-click root]", "3. Запустите Shizuku + Shark-en [One-click root]", "3. เปิด Shizuku + Shark-en [One-click root]"},
      {"guide_step3_body", "Shizuku를 무선 디버깅(또는 PC ADB)으로 실행해 authorized 상태로 만들어요. Shark-en에서도 Shizuku 연결(authorized)을 확인한 뒤 Root manager를 KernelSU로 고르고 [One-click root]를 누르세요. 로그에 DONE이 뜨면 성공이에요. 실패하면 같은 부팅에서 연타하지 말고, 재부팅 후 한 번만 다시 시도하세요.", "Start Shizuku via wireless debugging (or PC ADB) until it shows authorized. In Shark-en, confirm Shizuku is authorized, choose KernelSU as the Root manager and tap [One-click root]. When the log shows DONE, temporary root is ready. If it fails, do not keep tapping in the same boot — reboot and try once more.", "通过无线调试（或电脑 ADB）启动 Shizuku，使其进入 authorized 状态。在 Shark-en 中确认 Shizuku 已授权（authorized），把 Root manager 选为 KernelSU，然后点按 [One-click root]。日志出现 DONE 即成功。失败时不要在同一次开机中反复点击，重启后只再试一次。", "ワイヤレスデバッグ（または PC の ADB）で Shizuku を起動し、authorized にします。Shark-en でも Shizuku の接続（authorized）を確認したら、Root manager を KernelSU にして [One-click root] を押します。ログに DONE と出れば成功です。失敗したら同じ起動中に連打せず、再起動後に一度だけ再試行してください。", "Запустите Shizuku через отладку по Wi-Fi (или ADB с ПК), пока он не станет authorized. В Shark-en убедитесь, что Shizuku подключён (authorized), выберите KernelSU как Root manager и нажмите [One-click root]. Появилось DONE в логе — временный root готов. Если не вышло, не нажимайте подряд в той же загрузке — перезагрузите устройство и попробуйте ещё раз один раз.", "เปิด Shizuku ผ่านการดีบักไร้สาย (หรือ ADB จากคอมพิวเตอร์) ให้ขึ้น authorized ใน Shark-en ตรวจสอบว่า Shizuku เชื่อมต่อ (authorized) แล้วเลือก Root manager เป็น KernelSU และแตะ [One-click root] ถ้าล็อกขึ้น DONE แปลว่ารูทชั่วคราวพร้อมแล้ว ถ้าล้มเหลว อย่ากดซ้ำในการบูตเดิม ให้รีบูตแล้วลองใหม่อีกครั้งเดียว"},
      {"guide_step4_title", "4. KernelSU에서 PadFont 허용", "4. Allow PadFont in KernelSU", "4. 在 KernelSU 中允许 PadFont", "4. KernelSU で PadFont を許可", "4. Разрешите PadFont в KernelSU", "4. อนุญาต PadFont ใน KernelSU"},
      {"guide_step4_body", "KernelSU 매니저 → [슈퍼유저] 탭에서 PadFont를 허용하세요. PadFont로 돌아오면 맨 위 [다시 확인]을 눌러 '임시 루팅 (su) 연결됨'으로 바뀌는지 확인하면 돼요.", "Open KernelSU Manager → [Superuser] tab and allow PadFont. Back in PadFont, tap [Check again] at the top and confirm the Temporary root (su) row turns Connected.", "打开 KernelSU 管理器 → [超级用户] 标签，允许 PadFont。回到 PadFont 后点按顶部的 [重新检查]，确认“临时 root(su)”变为已连接即可。", "KernelSU マネージャー → [スーパーユーザー] タブで PadFont を許可します。PadFont に戻ったら上部の [再確認] を押し、「一時 root(su)」が接続済みに変われば OK です。", "Откройте KernelSU Manager → вкладка [Суперпользователь] и разрешите PadFont. Вернувшись в PadFont, нажмите [Проверить снова] вверху и убедитесь, что строка «Временный root (su)» стала «Подключено».", "เปิด KernelSU Manager → แท็บ [ซูเปอร์ยูสเซอร์] แล้วอนุญาต PadFont กลับมาที่ PadFont แตะ [ตรวจสอบอีกครั้ง] ด้านบน แล้วดูว่ารายการ 'รูทชั่วคราว (su)' เปลี่ยนเป็นเชื่อมต่อแล้ว"},
      {"guide_step5_title", "5. PadFont에서 폰트 고르고 적용", "5. Pick and apply a font in PadFont", "5. 在 PadFont 中选择并应用字体", "5. PadFont でフォントを選んで適用", "5. Выберите шрифт в PadFont и примените его", "5. เลือกฟอนต์และใช้งานใน PadFont"},
      {"guide_step5_body", "FONT 카드에서 .ttf 또는 .otf 파일을 고르고, 적용 범위(한글 + 영문 / 한글만 / 영문만)를 선택한 뒤 [폰트 적용]을 누르세요.", "In the FONT card pick a .ttf or .otf file, choose the apply scope (Korean + English / Korean only / English only) and tap [Apply font].", "在 FONT 卡片中选择 .ttf 或 .otf 文件，选择应用范围（韩文 + 英文 / 仅韩文 / 仅英文），然后点按 [应用字体]。", "FONT カードで .ttf または .otf ファイルを選び、適用範囲（韓国語 + 英語 / 韓国語のみ / 英語のみ）を選んで [フォントを適用] を押します。", "В карточке FONT выберите файл .ttf или .otf, укажите область применения (корейский + английский / только корейский / только английский) и нажмите [Применить шрифт].", "ในการ์ด FONT เลือกไฟล์ .ttf หรือ .otf เลือกขอบเขตการใช้งาน (เกาหลี + อังกฤษ / เกาหลีเท่านั้น / อังกฤษเท่านั้น) แล้วแตะ [ใช้ฟอนต์]"},
      {"guide_step6_title", "6. 소프트 리부팅 (일반 재부팅 금지!)", "6. Soft reboot (never a normal reboot!)", "6. 软重启（禁止普通重启！）", "6. ソフトリブート（通常の再起動は禁止！）", "6. Мягкая перезагрузка (обычную перезагрузку не использовать!)", "6. รีบูตแบบซอฟต์ (ห้ามรีบูตปกติ!)"},
      {"guide_step6_body", "[소프트 리부팅]을 누르면 10~20초 뒤 시스템 전체에 폰트가 적용돼요. 일반 재부팅(전원 꺼짐)은 임시 루팅과 폰트가 풀리니 쓰지 마세요.", "Tap [Soft reboot] and the font takes effect system-wide after 10–20 seconds. A normal reboot (power off) clears temporary root and the font, so do not use it.", "点按 [软重启]，10~20 秒后字体会应用到整个系统。普通重启（关机）会清除临时 root 和字体，请不要使用。", "[ソフトリブート] を押すと 10〜20 秒後にシステム全体へフォントが反映されます。通常の再起動（電源オフ）は一時 root とフォントが解除されるので使わないでください。", "Нажмите [Мягкая перезагрузка] — через 10–20 секунд шрифт применится ко всей системе. Обычная перезагрузка (выключение) сбрасывает временный root и шрифт — не используйте её.", "แตะ [รีบูตแบบซอฟต์] แล้วฟอนต์จะถูกใช้ทั่วทั้งระบบใน 10–20 วินาที อย่าใช้การรีบูตปกติ (ปิดเครื่อง) เพราะรูทชั่วคราวและฟอนต์จะหลุด"},
      {"guide_pc_title", "PC(Windows)에서 한 번에 설치하기", "Install everything at once from a Windows PC", "在电脑（Windows）上一次安装", "PC（Windows）からまとめてインストール", "Установка всего сразу с ПК (Windows)", "ติดตั้งทั้งหมดในครั้งเดียวจากคอมพิวเตอร์ (Windows)"},
      {"guide_pc_desc", "PowerShell을 열고 아래 한 줄을 붙여넣은 뒤 Enter를 누르세요. (명령 프롬프트(CMD)라면 그 아래 CMD 명령어를 쓰세요.) ADB가 없으면 Google 공식 platform-tools를 자동으로 받고, 연결된 태블릿에 KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont(최신)를 자동으로 내려받아 설치해요. 마지막에 PASS / FAIL / SKIP / UNKNOWN 점검표로 결과를 보여 줘요.", "Open PowerShell, paste the one line below and press Enter. (In Command Prompt (CMD), use the CMD command below instead.) If ADB is missing it downloads Google's official platform-tools, then fetches and installs KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont (latest) on the connected tablet. It ends with a PASS / FAIL / SKIP / UNKNOWN summary table.", "打开 PowerShell，粘贴下面这一行后按 Enter。（使用命令提示符（CMD）时请用下方的 CMD 命令。）如果没有 ADB，会自动下载 Google 官方的 platform-tools，然后在已连接的平板上自动下载并安装 KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont（最新）。最后会用 PASS / FAIL / SKIP / UNKNOWN 检查表显示结果。", "PowerShell を開いて下の 1 行を貼り付け、Enter を押します。（コマンド プロンプト（CMD）なら下の CMD コマンドを使ってください。）ADB がなければ Google 公式の platform-tools を自動で取得し、接続されたタブレットに KernelSU v3.3.1・Shizuku・Shark-en v2.6.1・PadFont（最新）を自動でダウンロードしてインストールします。最後に PASS / FAIL / SKIP / UNKNOWN のチェック表で結果を表示します。", "Откройте PowerShell, вставьте строку ниже и нажмите Enter. (В командной строке CMD используйте команду для CMD ниже.) Если ADB не установлен, скрипт скачает официальные platform-tools от Google, а затем загрузит и установит на планшет KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont (последний). В конце выводится сводка PASS / FAIL / SKIP / UNKNOWN.", "เปิด PowerShell วางบรรทัดด้านล่างแล้วกด Enter (ถ้าใช้ Command Prompt (CMD) ให้ใช้คำสั่ง CMD ด้านล่างแทน) ถ้าไม่มี ADB สคริปต์จะดาวน์โหลด platform-tools ทางการของ Google ให้ แล้วดาวน์โหลดและติดตั้ง KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont (ล่าสุด) ลงแท็บเล็ตที่เชื่อมต่อให้อัตโนมัติ และแสดงตารางสรุปผลแบบ PASS / FAIL / SKIP / UNKNOWN ตอนท้าย"},
      {"guide_pc_copy", "명령어 복사", "Copy command", "复制命令", "コマンドをコピー", "Скопировать команду", "คัดลอกคำสั่ง"},
      {"guide_pc_copied", "명령어를 복사했어요. PowerShell 창에 붙여넣고 Enter를 누르세요.", "Command copied. Paste it into PowerShell and press Enter.", "已复制命令。请粘贴到 PowerShell 窗口并按 Enter。", "コマンドをコピーしました。PowerShell の画面に貼り付けて Enter を押してください。", "Команда скопирована. Вставьте её в окно PowerShell и нажмите Enter.", "คัดลอกคำสั่งแล้ว วางในหน้าต่าง PowerShell แล้วกด Enter"},
      {"guide_pc_copied_cmd", "CMD 명령어를 복사했어요. 명령 프롬프트(CMD) 창에 붙여넣고 Enter를 누르세요.", "CMD command copied. Paste it into the Command Prompt (CMD) window and press Enter.", "已复制 CMD 命令。请粘贴到命令提示符（CMD）窗口并按 Enter。", "CMD コマンドをコピーしました。コマンド プロンプト（CMD）に貼り付けて Enter を押してください。", "Команда CMD скопирована. Вставьте её в окно командной строки (CMD) и нажмите Enter.", "คัดลอกคำสั่ง CMD แล้ว วางในหน้าต่าง Command Prompt (CMD) แล้วกด Enter"},
      {"guide_pc_manual", "USB 디버깅 허용 팝업, Shizuku 시작, Shark-en [One-click root], KernelSU 슈퍼유저 허용은 Android 보안 때문에 태블릿에서 직접 눌러야 해요. 스크립트는 앱 설치까지만 자동으로 해 줍니다.", "The USB debugging allow popup, starting Shizuku, Shark-en [One-click root] and the KernelSU superuser prompt must be tapped on the tablet for Android security reasons. The script only automates installing the apps.", "USB 调试允许弹窗、启动 Shizuku、Shark-en [One-click root] 以及 KernelSU 超级用户授权，出于 Android 安全限制都必须在平板上亲自点按。脚本只负责自动安装应用。", "USB デバッグの許可ポップアップ、Shizuku の起動、Shark-en [One-click root]、KernelSU のスーパーユーザー許可は Android のセキュリティ上、タブレットで直接押す必要があります。スクリプトはアプリのインストールまでを自動化します。", "Подтверждение отладки по USB, запуск Shizuku, Shark-en [One-click root] и выдачу прав суперпользователя в KernelSU по требованиям безопасности Android нужно нажимать на самом планшете. Скрипт автоматизирует только установку приложений.", "การยืนยันการดีบัก USB การเปิด Shizuku การกด [One-click root] ใน Shark-en และการอนุญาตซูเปอร์ยูสเซอร์ใน KernelSU ต้องแตะบนแท็บเล็ตเองเพราะความปลอดภัยของ Android สคริปต์ช่วยอัตโนมัติเพียงการติดตั้งแอปเท่านั้น"},
      {"guide_faq_title", "자주 묻는 질문 · 주의사항", "FAQ · Cautions", "常见问题 · 注意事项", "よくある質問・注意事項", "Частые вопросы · Меры предосторожности", "คำถามที่พบบ่อย · ข้อควรระวัง"},
      {"guide_faq1", "Q. KernelSU를 최신 버전으로 업데이트해도 되나요?\nA. 안 돼요. v3.3.2 이상으로 올리면 커널 LKM과 버전이 어긋나 소프트 리부팅이 안 될 수 있어요. v3.3.1을 유지하세요.", "Q. Can I update KernelSU to the newest version?\nA. No. v3.3.2 or newer can mismatch the kernel LKM and break soft reboot. Stay on v3.3.1.", "Q. 可以把 KernelSU 更新到最新版本吗？\nA. 不行。升到 v3.3.2 以上会与内核 LKM 版本不一致，导致软重启失效。请保持 v3.3.1。", "Q. KernelSU を最新版に更新してもいいですか？\nA. だめです。v3.3.2 以上にするとカーネル LKM とバージョンが合わなくなり、ソフトリブートが効かなくなることがあります。v3.3.1 のまま使ってください。", "Q. Можно обновить KernelSU до последней версии?\nA. Нет. Версия v3.3.2 и новее может не совпасть с LKM ядра и сломать мягкую перезагрузку. Оставайтесь на v3.3.1.", "Q. อัปเดต KernelSU เป็นเวอร์ชันล่าสุดได้ไหม\nA. ไม่ได้ ถ้าอัปเป็น v3.3.2 ขึ้นไปจะไม่ตรงกับ LKM ของเคอร์เนลและรีบูตแบบซอฟต์อาจไม่ทำงาน ให้ใช้ v3.3.1 ต่อไป"},
      {"guide_faq2", "Q. 실수로 완전 재부팅했어요. 어떻게 되돌리나요?\nA. Shark-en으로 임시 루팅 → KernelSU에서 PadFont 허용 → [저장된 폰트 재적용] → [소프트 리부팅] 순서로 하면 돼요. 설치한 앱과 설정은 그대로 남아 있어요.", "Q. I rebooted fully by mistake. How do I restore the font?\nA. Shark-en temporary root → allow PadFont in KernelSU → [Reapply saved font] → [Soft reboot], in that order. Your installed apps and settings stay as they are.", "Q. 不小心完全重启了，怎么恢复？\nA. 按 Shark-en 临时 root → 在 KernelSU 中允许 PadFont → [重新应用已保存字体] → [软重启] 的顺序操作即可。已安装的应用和设置都会保留。", "Q. うっかり通常の再起動をしてしまいました。元に戻すには？\nA. Shark-en で一時 root → KernelSU で PadFont を許可 → [保存済みフォントを再適用] → [ソフトリブート] の順で行えば大丈夫です。インストールしたアプリと設定はそのまま残っています。", "Q. Я случайно сделал полную перезагрузку. Как вернуть шрифт?\nA. Временный root через Shark-en → разрешить PadFont в KernelSU → [Применить сохранённый шрифт снова] → [Мягкая перезагрузка] — в этом порядке. Установленные приложения и настройки сохраняются.", "Q. เผลอรีบูตเต็มรูปแบบไปแล้ว จะย้อนกลับอย่างไร\nA. ทำตามลำดับ รูทชั่วคราวด้วย Shark-en → อนุญาต PadFont ใน KernelSU → [ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง] → [รีบูตแบบซอฟต์] แอปและค่าที่ตั้งไว้ยังอยู่ครบ"},
      {"guide_faq3", "Q. 폰트가 이상하게 보이거나 적용이 안 돼요.\nA. [순정 복구] → [소프트 리부팅]으로 바로 되돌릴 수 있어요. 한글이 없는 폰트로 한글 범위를 적용하면 □□□로 보이므로 앱이 미리 경고하고 적용 버튼을 잠급니다.", "Q. The font looks wrong or does not apply.\nA. [Restore stock] → [Soft reboot] brings everything back at once. A font without Korean glyphs would show □□□, so the app warns you and locks the apply button.", "Q. 字体显示异常或没有生效。\nA. [恢复原厂字体] → [软重启] 即可立刻还原。用不含韩文的字体应用韩文范围会显示 □□□，所以应用会先警告并锁定应用按钮。", "Q. フォントの表示がおかしい、または適用されません。\nA. [純正に復元] → [ソフトリブート] ですぐ戻せます。韓国語グリフがないフォントで韓国語範囲を適用すると □□□ になるため、アプリは事前に警告して適用ボタンをロックします。", "Q. Шрифт выглядит странно или не применяется.\nA. [Восстановить стандартный] → [Мягкая перезагрузка] сразу всё вернут. Шрифт без корейских глифов дал бы □□□, поэтому приложение предупреждает и блокирует кнопку применения.", "Q. ฟอนต์แสดงผลแปลก ๆ หรือใช้งานไม่ได้\nA. [คืนค่าเป็นแบบเดิม] → [รีบูตแบบซอฟต์] จะย้อนกลับได้ทันที ถ้าใช้ฟอนต์ที่ไม่มีภาษาเกาหลีกับขอบเขตภาษาเกาหลีจะเห็นเป็น □□□ แอปจึงเตือนล่วงหน้าและล็อกปุ่มใช้งานไว้"},
      {"guide_faq4", "Q. Shark-en [One-click root]가 실패해요.\nA. 같은 부팅에서 연타하지 말고 재부팅한 뒤 한 번만 다시 시도하세요. 그때도 안 되면 재부팅 후 Shizuku 연결(authorized)을 다시 확인하세요.", "Q. Shark-en [One-click root] fails.\nA. Do not tap repeatedly in the same boot: reboot and try once more. If it still fails, reboot and check that Shizuku is authorized again.", "Q. Shark-en [One-click root] 失败。\nA. 不要在同一次开机中反复点按，重启后只再试一次。仍然失败时，重启并重新确认 Shizuku 已授权（authorized）。", "Q. Shark-en [One-click root] が失敗します。\nA. 同じ起動中に連打せず、再起動してから一度だけ試し直してください。それでもだめなら再起動し、Shizuku の接続（authorized）を確認し直してください。", "Q. Shark-en [One-click root] не срабатывает.\nA. Не нажимайте подряд в той же загрузке: перезагрузите устройство и попробуйте ещё раз один раз. Если снова не вышло, перезагрузите и проверьте, что Shizuku снова authorized.", "Q. Shark-en [One-click root] ล้มเหลว\nA. อย่ากดซ้ำในการบูตเดิม ให้รีบูตแล้วลองใหม่อีกครั้งเดียว ถ้ายังไม่ได้ ให้รีบูตแล้วตรวจสอบว่า Shizuku เชื่อมต่อ (authorized) อีกครั้ง"},
      {"guide_faq5", "Q. Google Play·Chrome·Gmail 안의 글자는 왜 그대로인가요?\nA. 이 앱들은 자체 다운로드 폰트(FontsProvider)를 써서 시스템 폰트를 거치지 않아요. 정상 동작이고, 나머지 앱과 시스템 UI에는 적용됩니다.", "Q. Why does text inside Google Play, Chrome or Gmail stay the same?\nA. Those apps use their own downloadable fonts (FontsProvider) instead of the system font. This is normal; other apps and the system UI do change.", "Q. 为什么 Google Play、Chrome、Gmail 里的文字没有变化？\nA. 这些应用使用自带的下载字体（FontsProvider），不经过系统字体。这是正常现象，其他应用和系统界面会正常应用。", "Q. Google Play・Chrome・Gmail の中の文字が変わらないのはなぜですか？\nA. これらのアプリは独自のダウンロードフォント（FontsProvider）を使い、システムフォントを通らないためです。正常な動作で、ほかのアプリとシステム UI には反映されます。", "Q. Почему текст в Google Play, Chrome или Gmail не изменился?\nA. Эти приложения используют собственные загружаемые шрифты (FontsProvider) в обход системного шрифта. Это нормально: остальные приложения и системный интерфейс меняются.", "Q. ทำไมข้อความใน Google Play · Chrome · Gmail ยังเหมือนเดิม\nA. แอปเหล่านี้ใช้ฟอนต์ที่ดาวน์โหลดเอง (FontsProvider) ไม่ผ่านฟอนต์ระบบ จึงเป็นปกติ แอปอื่นและ UI ของระบบจะเปลี่ยนตาม"},
      {"guide_faq6", "Q. Ember가 이미 설치되어 있어도 되나요?\nA. 네. PadFont는 Zygisk Next·Vector·Ember 훅을 쓰지 않고 /data/adb/padfont/ 폴더만 써서 Ember(/data/adb/oppopilot/)와 섞이지 않아요. 다만 두 앱을 동시에 적용할 필요는 없으니 하나만 쓰는 걸 권해요.", "Q. Is it OK if Ember is already installed?\nA. Yes. PadFont uses no Zygisk Next, Vector or Ember hooks and only writes to /data/adb/padfont/, separate from Ember (/data/adb/oppopilot/). Still, there is no need to apply both — use just one.", "Q. 已经安装了 Ember 也可以吗？\nA. 可以。PadFont 不使用 Zygisk Next、Vector 或 Ember 钩子，只使用 /data/adb/padfont/ 文件夹，不会与 Ember（/data/adb/oppopilot/）混在一起。不过没必要同时使用两个应用，建议只用一个。", "Q. Ember がすでに入っていても大丈夫ですか？\nA. はい。PadFont は Zygisk Next・Vector・Ember フックを使わず、/data/adb/padfont/ フォルダーだけを使うので Ember（/data/adb/oppopilot/）とは混ざりません。ただし 2 つのアプリを同時に適用する必要はないので、どちらか 1 つがおすすめです。", "Q. Ничего страшного, если Ember уже установлен?\nA. Да. PadFont не использует Zygisk Next, Vector и хуки Ember и пишет только в /data/adb/padfont/, отдельно от Ember (/data/adb/oppopilot/). Но применять оба приложения одновременно не нужно — достаточно одного.", "Q. ถ้าติดตั้ง Ember ไว้แล้วจะได้ไหม\nA. ได้ PadFont ไม่ใช้ Zygisk Next · Vector หรือฮุกของ Ember และใช้เฉพาะโฟลเดอร์ /data/adb/padfont/ จึงไม่ปนกับ Ember (/data/adb/oppopilot/) อย่างไรก็ตาม ไม่จำเป็นต้องใช้ทั้งสองแอปพร้อมกัน แนะนำให้ใช้แค่อันเดียว"},
      {"guide_faq7", "Q. 버튼을 눌러도 앱 안에서 다운로드가 안 되나요?\nA. 네. PadFont는 인터넷 권한이 0개라 앱이 파일을 직접 받지 않아요. 버튼은 브라우저로 공식 페이지를 열고, 브라우저를 열 수 없으면 링크를 클립보드에 복사해 드려요.", "Q. Tapping a button does not download anything inside the app?\nA. Right. PadFont has no INTERNET permission, so it never downloads files. The buttons open the official page in your browser and, if no browser can open, copy the link to the clipboard instead.", "Q. 点按按钮后应用内不会下载文件吗？\nA. 是的。PadFont 没有网络权限，应用不会自行下载文件。按钮会用浏览器打开官方页面；如果无法打开浏览器，则会把链接复制到剪贴板。", "Q. ボタンを押してもアプリ内でダウンロードされないのですか？\nA. はい。PadFont にはインターネット権限がないため、アプリがファイルを直接取得することはありません。ボタンはブラウザで公式ページを開き、ブラウザを開けない場合はリンクをクリップボードにコピーします。", "Q. По нажатию кнопки внутри приложения ничего не скачивается?\nA. Верно. У PadFont нет разрешения INTERNET, поэтому приложение само файлы не скачивает. Кнопки открывают официальную страницу в браузере, а если браузер не открывается — копируют ссылку в буфер обмена.", "Q. กดปุ่มแล้วทำไมแอปไม่ดาวน์โหลดไฟล์ให้\nA. ถูกต้อง PadFont ไม่มีสิทธิ์ INTERNET แอปจึงไม่ดาวน์โหลดไฟล์เอง ปุ่มจะเปิดหน้าทางการในเบราว์เซอร์ และถ้าเปิดเบราว์เซอร์ไม่ได้จะคัดลอกลิงก์ไปยังคลิปบอร์ดให้แทน"},
      {"guide_pc_copy_cmd", "CMD 명령어 복사", "Copy CMD command", "复制 CMD 命令", "CMD コマンドをコピー", "Скопировать команду для CMD", "คัดลอกคำสั่ง CMD"},
      {"guide_pc_cmd_desc", "명령 프롬프트(CMD)에서는 이 명령어를 붙여넣으세요:", "In Command Prompt (CMD), paste this command instead:", "在命令提示符（CMD）中请粘贴这条命令：", "コマンド プロンプト（CMD）ではこちらを貼り付けてください:", "В командной строке (CMD) вставьте эту команду:", "ใน Command Prompt (CMD) ให้วางคำสั่งนี้แทน:"},
      {"guide_pc_lang_note", "스크립트 안내는 PC 언어를 자동으로 따라가요. 바꾸려면 %1$s 처럼 -Lang을 붙이세요.", "Script messages follow your PC language automatically. To force one, use: %1$s", "脚本提示会自动跟随电脑语言。如需指定，请使用：%1$s", "スクリプトの案内も PC の言語に自動で従います。変えるには %1$s のように -Lang を付けてください。", "Сообщения скрипта следуют языку вашего ПК. Чтобы выбрать язык вручную: %1$s", "ข้อความในสคริปต์จะตามภาษาของคอมพิวเตอร์อัตโนมัติ ถ้าต้องการกำหนดเองให้ใช้: %1$s"},
      {"guide_faq8", "Q. PadFont가 Breeno나 기본 어시스턴트, safecenter 설정도 바꾸나요?\nA. 아니요. PadFont는 시스템 폰트만 바꿔요. Breeno 비활성화, 기본 어시스턴트 변경, safecenter_system_optimization 수정은 절대 하지 않아요(그건 PadCTS의 역할이에요).", "Q. Does PadFont also change Breeno, the default assistant or safecenter settings?\nA. No. PadFont only changes system fonts. It never disables Breeno, changes the default assistant, or edits safecenter_system_optimization (that is PadCTS's job).", "Q. PadFont 会顺便更改 Breeno、默认助手或 safecenter 设置吗？\nA. 不会。PadFont 只更换系统字体，绝不会停用 Breeno、更改默认助手或修改 safecenter_system_optimization（那是 PadCTS 的工作）。", "Q. PadFont は Breeno やデフォルト アシスタント、safecenter の設定も変えますか？\nA. いいえ。PadFont はシステムフォントだけを変更します。Breeno の無効化、デフォルト アシスタントの変更、safecenter_system_optimization の修正は一切行いません（それは PadCTS の役割です）。", "Q. PadFont также меняет Breeno, помощника по умолчанию или настройки safecenter?\nA. Нет. PadFont меняет только системные шрифты. Он никогда не отключает Breeno, не меняет помощника по умолчанию и не правит safecenter_system_optimization (это задача PadCTS).", "Q. PadFont เปลี่ยน Breeno ผู้ช่วยเริ่มต้น หรือการตั้งค่า safecenter ด้วยไหม\nA. ไม่ PadFont เปลี่ยนเฉพาะฟอนต์ระบบ ไม่ปิด Breeno ไม่เปลี่ยนผู้ช่วยเริ่มต้น และไม่แก้ safecenter_system_optimization (นั่นเป็นหน้าที่ของ PadCTS)"},
      {"footer_credit", "GPL-3.0-only · 폰트 패치 규칙 참고: wolfdate25/ember", "GPL-3.0-only · font patch rules based on: wolfdate25/ember", "GPL-3.0-only · 字体补丁规则参考：wolfdate25/ember", "GPL-3.0-only · フォントパッチ規則の参考: wolfdate25/ember", "GPL-3.0-only · правила патча шрифтов по мотивам: wolfdate25/ember", "GPL-3.0-only · กฎการแพตช์ฟอนต์อ้างอิง: wolfdate25/ember"},
      {"busy_loading_font", "폰트 파일을 불러오는 중…", "Loading the font file…", "正在加载字体文件…", "フォントファイルを読み込み中…", "Загрузка файла шрифта…", "กำลังโหลดไฟล์ฟอนต์…"},
      {"busy_applying", "폰트를 준비하고 마운트하는 중…", "Preparing and mounting the font…", "正在准备并挂载字体…", "フォントを準備してマウント中…", "Подготовка и монтирование шрифта…", "กำลังเตรียมและเมานต์ฟอนต์…"},
      {"busy_restoring", "순정 복구 중…", "Restoring stock font…", "正在恢复原厂字体…", "純正に復元中…", "Восстановление стандартного шрифта…", "กำลังคืนค่าเป็นแบบเดิม…"},
      {"busy_reapplying", "저장된 폰트를 다시 마운트하는 중…", "Remounting the saved font…", "正在重新挂载已保存字体…", "保存済みフォントを再マウント中…", "Повторное монтирование сохранённого шрифта…", "กำลังเมานต์ฟอนต์ที่บันทึกไว้ใหม่…"},
      {"busy_soft_reboot", "소프트 리부팅 중…", "Soft rebooting…", "正在软重启…", "ソフトリブート中…", "Мягкая перезагрузка…", "กำลังรีบูตแบบซอฟต์…"},
      {"err_open_file", "파일을 열 수 없어요.", "Could not open the file.", "无法打开文件。", "ファイルを開けません。", "Не удалось открыть файл.", "เปิดไฟล์ไม่ได้"},
      {"err_too_large", "폰트 파일이 48MB 제한을 넘어요.", "The font file exceeds the 48 MB limit.", "字体文件超过 48MB 限制。", "フォントファイルが 48MB の上限を超えています。", "Файл шрифта превышает лимит 48 МБ.", "ไฟล์ฟอนต์เกินขีดจำกัด 48MB"},
      {"dialog_apply_title", "폰트를 적용할까요?", "Apply this font?", "要应用字体吗？", "フォントを適用しますか？", "Применить шрифт?", "ใช้ฟอนต์นี้หรือไม่"},
      {"dialog_apply_message", "%1$s (%2$s)\n\n시스템 파티션은 수정하지 않고 임시 마운트만 해요.\n적용 후 [소프트 리부팅]을 하면 모든 앱에 반영됩니다.", "%1$s (%2$s)\n\nThe system partition is not modified — only a temporary mount is used.\nAfter applying, tap [Soft reboot] to apply it to all apps.", "%1$s (%2$s)\n\n不会修改系统分区，只做临时挂载。\n应用后点按 [软重启]，即可对所有应用生效。", "%1$s (%2$s)\n\nシステムパーティションは変更せず、一時マウントのみ行います。\n適用後に [ソフトリブート] するとすべてのアプリに反映されます。", "%1$s (%2$s)\n\nСистемный раздел не изменяется — используется только временное монтирование.\nПосле применения нажмите [Мягкая перезагрузка], чтобы изменения применились ко всем приложениям.", "%1$s (%2$s)\n\nไม่แก้ไขพาร์ทิชันระบบ เมานต์แบบชั่วคราวเท่านั้น\nหลังใช้งานแตะ [รีบูตแบบซอฟต์] เพื่อให้มีผลกับทุกแอป"},
      {"btn_cancel", "취소", "Cancel", "取消", "キャンセル", "Отмена", "ยกเลิก"},
      {"btn_apply", "적용", "Apply", "应用", "適用", "Применить", "ใช้"},
      {"err_apply_exception", "적용 중 오류: %1$s", "Error while applying: %1$s", "应用时出错：%1$s", "適用中のエラー: %1$s", "Ошибка при применении: %1$s", "เกิดข้อผิดพลาดขณะใช้งาน: %1$s"},
      {"dialog_applied_title", "적용 준비 완료", "Ready to apply", "应用准备完成", "適用の準備完了", "Готово к применению", "เตรียมใช้งานเสร็จแล้ว"},
      {"dialog_reboot_now_q", "%1$s\n\n지금 소프트 리부팅할까요?", "%1$s\n\nSoft reboot now?", "%1$s\n\n要现在软重启吗？", "%1$s\n\n今すぐソフトリブートしますか？", "%1$s\n\nВыполнить мягкую перезагрузку сейчас?", "%1$s\n\nรีบูตแบบซอฟต์ตอนนี้หรือไม่"},
      {"dialog_restore_title", "순정 폰트로 복구할까요?", "Restore the stock font?", "要恢复原厂字体吗？", "純正フォントに復元しますか？", "Восстановить стандартный шрифт?", "คืนค่าเป็นฟอนต์เดิมหรือไม่"},
      {"dialog_restore_message", "임시 마운트를 모두 해제하고 저장된 폰트 사본과 남은 준비 파일을 삭제해요.\n소프트 리부팅 후 모든 앱이 순정 폰트로 돌아갑니다.", "Unmount everything, and delete the saved font copy and leftover staging files.\nAfter a soft reboot, all apps return to the stock font.", "解除所有临时挂载，并删除已保存的字体副本和剩余准备文件。\n软重启后所有应用恢复原厂字体。", "一時マウントをすべて解除し、保存済みフォントのコピーと残った準備ファイルを削除します。\nソフトリブート後、すべてのアプリが純正フォントに戻ります。", "Все временные монтирования снимаются, сохранённая копия шрифта и оставшиеся подготовительные файлы удаляются.\nПосле мягкой перезагрузки все приложения вернутся к стандартному шрифту.", "ยกเลิกการเมานต์ชั่วคราวทั้งหมด และลบสำเนาฟอนต์ที่บันทึกไว้กับไฟล์เตรียมการที่เหลือ\nหลังรีบูตแบบซอฟต์ ทุกแอปจะกลับเป็นฟอนต์เดิม"},
      {"btn_restore", "복구", "Restore", "恢复", "復元", "Восстановить", "คืนค่า"},
      {"err_restore_exception", "복구 중 오류: %1$s", "Error while restoring: %1$s", "恢复时出错：%1$s", "復元中のエラー: %1$s", "Ошибка при восстановлении: %1$s", "เกิดข้อผิดพลาดขณะคืนค่า: %1$s"},
      {"dialog_restored_title", "순정 복구 완료", "Stock font restored", "已恢复原厂字体", "純正に復元完了", "Стандартный шрифт восстановлен", "คืนค่าเป็นแบบเดิมเสร็จแล้ว"},
      {"dialog_reapply_title", "저장된 폰트를 재적용할까요?", "Reapply the saved font?", "要重新应用已保存字体吗？", "保存済みフォントを再適用しますか？", "Применить сохранённый шрифт снова?", "ใช้ฟอนต์ที่บันทึกไว้อีกครั้งหรือไม่"},
      {"dialog_reapply_message", "재부팅으로 풀린 임시 마운트를 저장된 폰트로 다시 채워요.\n재적용 후 [소프트 리부팅]을 하면 반영됩니다.", "Refill the temporary mount lost after a reboot with the saved font.\nAfter reapplying, tap [Soft reboot] to apply it.", "用已保存的字体重新填充因重启而失效的临时挂载。\n重新应用后点按 [软重启] 即可生效。", "再起動で解除された一時マウントを保存済みフォントで埋め直します。\n再適用後に [ソフトリブート] すると反映されます。", "Повторно заполняет временное монтирование, сброшенное перезагрузкой, сохранённым шрифтом.\nПосле повторного применения нажмите [Мягкая перезагрузка].", "เติมการเมานต์ชั่วคราวที่หลุดจากรีบูตด้วยฟอนต์ที่บันทึกไว้\nหลังใช้งานอีกครั้งแตะ [รีบูตแบบซอฟต์] เพื่อให้มีผล"},
      {"btn_reapply", "재적용", "Reapply", "重新应用", "再適用", "Применить снова", "ใช้อีกครั้ง"},
      {"err_reapply_exception", "재적용 중 오류: %1$s", "Error while reapplying: %1$s", "重新应用时出错：%1$s", "再適用中のエラー: %1$s", "Ошибка при повторном применении: %1$s", "เกิดข้อผิดพลาดขณะใช้อีกครั้ง: %1$s"},
      {"dialog_reapplied_title", "재적용 준비 완료", "Ready to reapply", "重新应用准备完成", "再適用の準備完了", "Готово к повторному применению", "เตรียมใช้อีกครั้งเสร็จแล้ว"},
      {"btn_later", "나중에", "Later", "稍后", "後で", "Позже", "ไว้ทีหลัง"},
      {"btn_reboot_now", "지금 소프트 리부팅", "Soft reboot now", "立即软重启", "今すぐソフトリブート", "Мягкая перезагрузка сейчас", "รีบูตแบบซอฟต์ตอนนี้"},
      {"dialog_reboot_title", "소프트 리부팅할까요?", "Soft reboot?", "要软重启吗？", "ソフトリブートしますか？", "Выполнить мягкую перезагрузку?", "รีบูตแบบซอฟต์หรือไม่"},
      {"dialog_reboot_message", "화면이 잠깐 꺼졌다가 10~20초 뒤 다시 켜져요. 임시 루팅은 유지되고 적용한 폰트가 시스템 전체에 반영됩니다.\n\n일반 재부팅(전원 꺼짐)은 임시 루팅이 풀리고 폰트가 순정으로 돌아가니 쓰지 마세요.", "The screen turns off briefly and comes back in 10–20 seconds. Temporary root is kept and the applied font takes effect system-wide.\n\nDo not use a normal reboot (power off): it clears temporary root and returns the font to stock.", "屏幕会短暂熄灭，10~20 秒后重新亮起。临时 root 会保留，已应用的字体将作用于整个系统。\n\n请勿使用普通重启（关机）：它会清除临时 root，字体也会恢复原厂。", "画面が一瞬消えて 10〜20 秒後に再び点灯します。一時 root は維持され、適用したフォントがシステム全体に反映されます。\n\n通常の再起動（電源オフ）は一時 root が解除されてフォントも純正に戻るので使わないでください。", "Экран ненадолго погаснет и снова включится через 10–20 секунд. Временный root сохраняется, и применённый шрифт действует по всей системе.\n\nНе используйте обычную перезагрузку (выключение): она сбрасывает временный root и возвращает стандартный шрифт.", "หน้าจอดับชั่วครู่แล้วกลับมาภายใน 10–20 วินาที รูทชั่วคราวยังคงอยู่ และฟอนต์ที่ใช้จะมีผลทั่วทั้งระบบ\n\nอย่าใช้การรีบูตปกติ (ปิดเครื่อง) เพราะจะยกเลิกรูทชั่วคราวและคืนฟอนต์เป็นแบบเดิม"},
      {"notice_soft_reboot_started", "소프트 리부팅을 시작했어요. 화면이 다시 켜질 때까지 기다려 주세요.", "Soft reboot started. Wait until the screen comes back on.", "已开始软重启。请等待屏幕重新亮起。", "ソフトリブートを開始しました。画面が再び点灯するまでお待ちください。", "Мягкая перезагрузка запущена. Подождите, пока экран снова включится.", "เริ่มรีบูตแบบซอฟต์แล้ว กรุณารอจนหน้าจอกลับมาติด"},
      {"err_root_not_connected_retry", "임시 루팅(su)이 연결되지 않았어요. Shark-en으로 임시 루팅 후 다시 시도하세요.", "Temporary root (su) is not connected. Get temporary root with Shark-en and try again.", "未连接临时 root(su)。请用 Shark-en 临时 root 后重试。", "一時 root(su) が接続されていません。Shark-en で一時 root してから再試行してください。", "Временный root (su) не подключён. Получите временный root через Shark-en и повторите попытку.", "ยังไม่ได้เชื่อมต่อรูทชั่วคราว (su) รูทชั่วคราวด้วย Shark-en แล้วลองใหม่"},
      {"err_no_nsenter_apply", "nsenter를 찾을 수 없어 임시 마운트를 적용할 수 없어요.", "nsenter was not found, so the temporary mount cannot be applied.", "找不到 nsenter，无法应用临时挂载。", "nsenter が見つからないため、一時マウントを適用できません。", "nsenter не найден, поэтому временное монтирование применить нельзя.", "ไม่พบ nsenter จึงใช้การเมานต์ชั่วคราวไม่ได้"},
      {"err_root_not_connected", "임시 루팅(su)이 연결되지 않았어요.", "Temporary root (su) is not connected.", "未连接临时 root(su)。", "一時 root(su) が接続されていません。", "Временный root (su) не подключён.", "ยังไม่ได้เชื่อมต่อรูทชั่วคราว (su)"},
      {"readiness_root_label", "임시 루팅 (su)", "Temporary root (su)", "临时 root(su)", "一時 root(su)", "Временный root (su)", "รูทชั่วคราว (su)"},
      {"readiness_storage_label", "마운트 · 폴더 쓰기", "Mount · folder write", "挂载 · 文件夹写入", "マウント · フォルダ書き込み", "Монтирование · запись в папку", "เมานต์ · เขียนโฟลเดอร์"},
      {"readiness_font_label", "적용 폰트 · 백업", "Applied font · backup", "已应用字体 · 备份", "適用フォント · バックアップ", "Применённый шрифт · копия", "ฟอนต์ที่ใช้ · สำรอง"},
      {"readiness_selinux_label", "SELinux", "SELinux", "SELinux", "SELinux", "SELinux", "SELinux"},
      {"saved_font_fallback", "저장된 폰트", "Saved font", "已保存字体", "保存済みフォント", "Сохранённый шрифт", "ฟอนต์ที่บันทึกไว้"},
      {"saved_label_format", "%1$s · %2$s", "%1$s · %2$s", "%1$s · %2$s", "%1$s · %2$s", "%1$s · %2$s", "%1$s · %2$s"},
      {"pill_checking", "확인 중…", "Checking…", "检查中…", "確認中…", "Проверка…", "กำลังตรวจสอบ…"},
      {"detail_checking", "다시 확인하는 중…", "Re-checking…", "正在重新检查…", "再確認中…", "Повторная проверка…", "กำลังตรวจสอบอีกครั้ง…"},
      {"pill_unavailable", "확인 불가", "Unavailable", "无法检查", "確認不可", "Недоступно", "ตรวจสอบไม่ได้"},
      {"detail_unknown_item", "알 수 없는 확인 항목이에요.", "Unknown check item.", "未知的检查项目。", "不明な確認項目です。", "Неизвестный пункт проверки.", "รายการตรวจสอบที่ไม่รู้จัก"},
      {"pill_connected", "연결됨", "Connected", "已连接", "接続済み", "Подключено", "เชื่อมต่อแล้ว"},
      {"detail_root_ok", "uid 0 · KernelSU 권한 허용됨", "uid 0 · KernelSU permission granted", "uid 0 · 已授予 KernelSU 权限", "uid 0 · KernelSU 権限許可済み", "uid 0 · разрешение KernelSU выдано", "uid 0 · อนุญาตสิทธิ์ KernelSU แล้ว"},
      {"pill_need_root", "권한 필요", "Root needed", "需要权限", "権限が必要", "Нужен root", "ต้องมีสิทธิ์"},
      {"detail_root_fail", "su 응답 없음 · Shark-en 임시 루팅 필요", "No su response · Shark-en temporary root needed", "su 无响应 · 需要 Shark-en 临时 root", "su 応答なし · Shark-en 一時 root が必要", "Нет ответа от su · нужен временный root через Shark-en", "ไม่มีการตอบรับจาก su · ต้องรูทชั่วคราวด้วย Shark-en"},
      {"detail_need_root_check", "su 권한이 있어야 확인할 수 있어요", "su access is required to check this", "需要 su 权限才能检查", "確認には su 権限が必要です", "Для проверки нужны права su", "ต้องมีสิทธิ์ su จึงจะตรวจสอบได้"},
      {"detail_tap_to_check", "항목을 눌러 다시 확인하세요", "Tap this item to check again", "点按此项重新检查", "項目をタップして再確認してください", "Нажмите на пункт, чтобы проверить снова", "แตะรายการนี้เพื่อตรวจสอบอีกครั้ง"},
      {"pill_no_nsenter", "nsenter 없음", "No nsenter", "无 nsenter", "nsenter なし", "Нет nsenter", "ไม่มี nsenter"},
      {"detail_no_nsenter", "/system/bin/nsenter가 없어 마운트 불가", "Cannot mount: /system/bin/nsenter is missing", "缺少 /system/bin/nsenter，无法挂载", "/system/bin/nsenter がないためマウント不可", "/system/bin/nsenter отсутствует, монтирование невозможно", "ไม่มี /system/bin/nsenter จึงเมานต์ไม่ได้"},
      {"pill_not_writable", "쓰기 불가", "Not writable", "无法写入", "書き込み不可", "Запись невозможна", "เขียนไม่ได้"},
      {"detail_not_writable", "/data/adb 폴더에 쓸 수 없어요", "Cannot write to the /data/adb folder", "无法写入 /data/adb 文件夹", "/data/adb フォルダに書き込めません", "Невозможно записать в папку /data/adb", "เขียนในโฟลเดอร์ /data/adb ไม่ได้"},
      {"pill_storage_ok", "가능", "Ready", "可用", "可能", "Готово", "พร้อม"},
      {"detail_storage_ok", "nsenter 있음 · /data/adb 쓰기 가능", "nsenter present · /data/adb writable", "有 nsenter · /data/adb 可写", "nsenter あり · /data/adb 書き込み可能", "nsenter есть · /data/adb доступна для записи", "มี nsenter · เขียน /data/adb ได้"},
      {"pill_applied", "적용 중", "Applied", "已应用", "適用中", "Применён", "ใช้งานอยู่"},
      {"detail_font_applied", "%1$d개 마운트 · 백업 %2$s", "%1$d mounts · backup %2$s", "%1$d 个挂载 · 备份 %2$s", "%1$d 件マウント · バックアップ %2$s", "Монтирований: %1$d · копия %2$s", "เมานต์ %1$d รายการ · สำรอง %2$s"},
      {"pill_no_backup", "백업 없음", "No backup", "无备份", "バックアップなし", "Нет копии", "ไม่มีสำรอง"},
      {"detail_font_no_backup", "%1$d개 마운트 · 저장된 폰트 없음", "%1$d mounts · no saved font", "%1$d 个挂载 · 无已保存字体", "%1$d 件マウント · 保存済みフォントなし", "Монтирований: %1$d · сохранённого шрифта нет", "เมานต์ %1$d รายการ · ไม่มีฟอนต์ที่บันทึกไว้"},
      {"pill_reapply_needed", "재적용 필요", "Reapply needed", "需要重新应用", "再適用が必要", "Нужно применить снова", "ต้องใช้อีกครั้ง"},
      {"detail_font_reapply_needed", "백업 %1$s · 마운트 없음", "backup %1$s · not mounted", "备份 %1$s · 无挂载", "バックアップ %1$s · マウントなし", "копия %1$s · не смонтировано", "สำรอง %1$s · ยังไม่เมานต์"},
      {"pill_stock", "순정", "Stock", "原厂", "純正", "Стандарт", "แบบเดิม"},
      {"detail_font_stock", "임시 마운트 없음 · 저장된 폰트 없음", "No temporary mounts · no saved font", "无临时挂载 · 无已保存字体", "一時マウントなし · 保存済みフォントなし", "Нет временных монтирований · сохранённого шрифта нет", "ไม่มีการเมานต์ชั่วคราว · ไม่มีฟอนต์ที่บันทึกไว้"},
      {"detail_selinux_enforcing", "강제 모드 · chcon 후 마운트", "Enforcing · chcon then mount", "强制模式 · chcon 后挂载", "強制モード · chcon 後にマウント", "Enforcing · chcon, затем монтирование", "โหมดบังคับ · chcon แล้วเมานต์"},
      {"detail_selinux_permissive", "관대 모드 · Enforcing 권장", "Permissive · Enforcing recommended", "宽容模式 · 建议 Enforcing", "寛容モード · Enforcing 推奨", "Permissive · рекомендуется Enforcing", "โหมดผ่อนปรน · แนะนำ Enforcing"},
      {"detail_selinux_disabled", "SELinux 꺼짐 · 설정 확인 필요", "SELinux off · check settings", "SELinux 已关闭 · 请检查设置", "SELinux オフ · 設定を確認", "SELinux отключён · проверьте настройки", "SELinux ปิดอยู่ · ตรวจสอบการตั้งค่า"},
      {"detail_selinux_unknown", "getenforce 결과를 읽지 못했어요", "Could not read the getenforce result", "无法读取 getenforce 结果", "getenforce の結果を読み取れませんでした", "Не удалось прочитать результат getenforce", "อ่านผลลัพธ์ getenforce ไม่ได้"},
      {"detail_status_loading", "상태를 불러오는 중…", "Loading status…", "正在加载状态…", "状態を読み込み中…", "Загрузка состояния…", "กำลังโหลดสถานะ…"},
      {"summary_checking", "확인 중…", "Checking…", "检查中…", "確認中…", "Проверка…", "กำลังตรวจสอบ…"},
      {"summary_checking_detail", "준비 상태를 확인하는 중…", "Checking readiness…", "正在检查准备状态…", "準備状態を確認中…", "Проверка готовности…", "กำลังตรวจสอบความพร้อม…"},
      {"summary_loading_detail", "다시 확인하는 중… (%1$d/%2$d 통과)", "Re-checking… (%1$d/%2$d passed)", "正在重新检查…（%1$d/%2$d 通过）", "再確認中… (%1$d/%2$d 合格)", "Повторная проверка… (пройдено %1$d/%2$d)", "กำลังตรวจสอบอีกครั้ง… (ผ่าน %1$d/%2$d)"},
      {"summary_ready_detail", "%1$d/%2$d 항목 통과 · 폰트를 골라 적용할 수 있어요", "%1$d/%2$d checks passed · choose a font to apply", "%1$d/%2$d 项通过 · 可选择字体应用", "%1$d/%2$d 項目合格 · フォントを選んで適用できます", "Пройдено %1$d/%2$d пунктов · выберите шрифт для применения", "ผ่าน %1$d/%2$d รายการ · เลือกฟอนต์เพื่อใช้งานได้"},
      {"summary_ready_badge", "%1$d/%2$d 준비됨", "%1$d/%2$d ready", "%1$d/%2$d 已就绪", "%1$d/%2$d 準備完了", "Готово %1$d/%2$d", "พร้อม %1$d/%2$d"},
      {"summary_action_badge", "%1$d/%2$d · 조치 필요", "%1$d/%2$d · action needed", "%1$d/%2$d · 需要处理", "%1$d/%2$d · 対応が必要", "%1$d/%2$d · требуется действие", "%1$d/%2$d · ต้องดำเนินการ"},
      {"summary_need_root", "임시 루팅(su)이 필요해요 · Shark-en + KernelSU", "Temporary root needed · Shark-en + KernelSU", "需要临时 root · Shark-en + KernelSU", "一時 root が必要 · Shark-en + KernelSU", "Нужен временный root · Shark-en + KernelSU", "ต้องมีรูทชั่วคราว · Shark-en + KernelSU"},
      {"summary_check_storage", "항목을 눌러 마운트 · 폴더 쓰기를 확인하세요", "Tap the item to check mount · folder write", "点按项目检查挂载 · 文件夹写入", "項目をタップしてマウント · フォルダ書き込みを確認してください", "Нажмите пункт, чтобы проверить монтирование и запись в папку", "แตะรายการเพื่อตรวจสอบเมานต์ · การเขียนโฟลเดอร์"},
      {"summary_no_nsenter", "nsenter가 없어 임시 마운트를 할 수 없어요", "nsenter is missing, so temporary mounting is not possible", "缺少 nsenter，无法进行临时挂载", "nsenter がないため一時マウントができません", "nsenter отсутствует, временное монтирование невозможно", "ไม่มี nsenter จึงเมานต์ชั่วคราวไม่ได้"},
      {"summary_not_writable", "/data/adb 폴더에 쓸 수 없어요 · 저장 공간 확인", "Cannot write to /data/adb · check free space", "无法写入 /data/adb 文件夹 · 请检查存储空间", "/data/adb フォルダに書き込めません · 空き容量を確認", "Невозможно записать в /data/adb · проверьте свободное место", "เขียนในโฟลเดอร์ /data/adb ไม่ได้ · ตรวจสอบพื้นที่ว่าง"},
      {"callout_root_ok_title", "임시 루팅 (su) 정상", "Temporary root (su) OK", "临时 root(su) 正常", "一時 root(su) 正常", "Временный root (su) в порядке", "รูทชั่วคราว (su) ปกติ"},
      {"callout_root_ok_text", "uid 0 확인. 바로 폰트를 적용할 수 있어요.", "uid 0 confirmed. You can apply a font right away.", "已确认 uid 0，可直接应用字体。", "uid 0 を確認しました。すぐにフォントを適用できます。", "uid 0 подтверждён. Можно сразу применить шрифт.", "ยืนยัน uid 0 แล้ว ใช้งานฟอนต์ได้ทันที"},
      {"callout_root_need_title", "임시 루팅이 필요해요", "Temporary root is needed", "需要临时 root", "一時 root が必要です", "Нужен временный root", "ต้องมีรูทชั่วคราว"},
      {"callout_root_need_fallback", "Shark-en v2.6.1로 임시 루팅(KernelSU v3.3.1)한 뒤 KernelSU 알림에서 PadFont의 su 요청을 허용하세요.", "Get temporary root with Shark-en v2.6.1 (KernelSU v3.3.1), then allow PadFont's su request in the KernelSU notification.", "用 Shark-en v2.6.1 获取临时 root（KernelSU v3.3.1），然后在 KernelSU 通知中允许 PadFont 的 su 请求。", "Shark-en v2.6.1 で一時 root（KernelSU v3.3.1）した後、KernelSU の通知で PadFont の su リクエストを許可してください。", "Получите временный root через Shark-en v2.6.1 (KernelSU v3.3.1), затем разрешите su-запрос PadFont в уведомлении KernelSU.", "รูทชั่วคราวด้วย Shark-en v2.6.1 (KernelSU v3.3.1) แล้วอนุญาตคำขอ su ของ PadFont ในการแจ้งเตือน KernelSU"},
      {"callout_storage_noroot_title", "마운트 · 폴더 쓰기 확인 불가", "Mount · folder write cannot be checked", "无法检查挂载 · 文件夹写入", "マウント · フォルダ書き込みを確認不可", "Невозможно проверить монтирование · запись в папку", "ตรวจสอบเมานต์ · การเขียนโฟลเดอร์ไม่ได้"},
      {"callout_storage_noroot_text", "su 권한이 있어야 확인할 수 있어요. Shark-en으로 임시 루팅 후 KernelSU에서 PadFont를 허용하세요.", "su access is required to check. Get temporary root with Shark-en, then allow PadFont in KernelSU.", "需要 su 权限才能检查。请用 Shark-en 临时 root 后在 KernelSU 中允许 PadFont。", "確認には su 権限が必要です。Shark-en で一時 root した後、KernelSU で PadFont を許可してください。", "Для проверки нужны права su. Получите временный root через Shark-en и разрешите PadFont в KernelSU.", "ต้องมีสิทธิ์ su จึงจะตรวจสอบได้ รูทชั่วคราวด้วย Shark-en แล้วอนุญาต PadFont ใน KernelSU"},
      {"callout_storage_unknown_title", "마운트 · 폴더 쓰기 미확인", "Mount · folder write unchecked", "挂载 · 文件夹写入未检查", "マウント · フォルダ書き込み未確認", "Монтирование · запись в папку не проверены", "ยังไม่ได้ตรวจสอบเมานต์ · การเขียนโฟลเดอร์"},
      {"callout_storage_unknown_text", "항목을 눌러 nsenter와 /data/adb 쓰기 가능 여부를 확인하세요.", "Tap this item to check nsenter and whether /data/adb is writable.", "点按此项检查 nsenter 以及 /data/adb 是否可写。", "項目をタップして nsenter と /data/adb への書き込み可否を確認してください。", "Нажмите на пункт, чтобы проверить nsenter и возможность записи в /data/adb.", "แตะรายการนี้เพื่อตรวจสอบ nsenter และการเขียน /data/adb"},
      {"callout_nsenter_missing_title", "nsenter를 찾지 못했어요", "nsenter not found", "找不到 nsenter", "nsenter が見つかりません", "nsenter не найден", "ไม่พบ nsenter"},
      {"callout_nsenter_missing_text", "/system/bin/nsenter가 없어 임시 마운트를 적용할 수 없습니다.", "/system/bin/nsenter is missing, so the temporary mount cannot be applied.", "缺少 /system/bin/nsenter，无法应用临时挂载。", "/system/bin/nsenter がないため一時マウントを適用できません。", "/system/bin/nsenter отсутствует, поэтому временное монтирование применить нельзя.", "ไม่มี /system/bin/nsenter จึงใช้การเมานต์ชั่วคราวไม่ได้"},
      {"callout_folder_unwritable_title", "폴더에 쓸 수 없어요", "Cannot write to the folder", "无法写入文件夹", "フォルダに書き込めません", "Невозможно записать в папку", "เขียนในโฟลเดอร์ไม่ได้"},
      {"callout_folder_unwritable_text", "/data/adb/padfont 폴더에 쓰기 권한이 없어요. 저장 공간과 루트 권한을 확인하세요.", "No write permission for /data/adb/padfont. Check free space and root access.", "没有 /data/adb/padfont 文件夹的写入权限。请检查存储空间和 root 权限。", "/data/adb/padfont フォルダへの書き込み権限がありません。空き容量と root 権限を確認してください。", "Нет прав на запись в папку /data/adb/padfont. Проверьте свободное место и права root.", "ไม่มีสิทธิ์เขียนโฟลเดอร์ /data/adb/padfont ตรวจสอบพื้นที่ว่างและสิทธิ์รูท"},
      {"callout_storage_ok_title", "마운트 · 폴더 쓰기 가능", "Mount · folder write available", "挂载 · 文件夹写入可用", "マウント · フォルダ書き込み可能", "Монтирование · запись в папку доступны", "เมานต์ · เขียนโฟลเดอร์ได้"},
      {"callout_storage_ok_text", "nsenter로 PID 1 마운트 네임스페이스에 접근할 수 있고 /data/adb/padfont에 쓸 수 있어요.", "nsenter can reach the PID 1 mount namespace and /data/adb/padfont is writable.", "可通过 nsenter 访问 PID 1 挂载命名空间，并可写入 /data/adb/padfont。", "nsenter で PID 1 のマウント名前空間にアクセスでき、/data/adb/padfont に書き込めます。", "С помощью nsenter доступно пространство имён монтирования PID 1, и в /data/adb/padfont можно писать.", "ใช้ nsenter เข้าถึงเนมสเปซการเมานต์ของ PID 1 และเขียนใน /data/adb/padfont ได้"},
      {"callout_font_noroot_title", "적용 폰트 · 백업 확인 불가", "Applied font · backup cannot be checked", "无法检查已应用字体 · 备份", "適用フォント · バックアップを確認不可", "Невозможно проверить применённый шрифт · копию", "ตรวจสอบฟอนต์ที่ใช้ · สำรองไม่ได้"},
      {"callout_font_noroot_text", "su 권한이 있어야 마운트와 백업 상태를 읽을 수 있어요. Shark-en으로 임시 루팅 후 다시 확인하세요.", "su access is required to read mount and backup status. Get temporary root with Shark-en, then check again.", "需要 su 权限才能读取挂载和备份状态。请用 Shark-en 临时 root 后重新检查。", "マウントとバックアップの状態を読むには su 権限が必要です。Shark-en で一時 root してから再確認してください。", "Чтобы прочитать состояние монтирования и копии, нужны права su. Получите временный root через Shark-en и проверьте снова.", "ต้องมีสิทธิ์ su จึงจะอ่านสถานะการเมานต์และสำรองได้ รูทชั่วคราวด้วย Shark-en แล้วตรวจสอบอีกครั้ง"},
      {"callout_font_ok_title", "적용 폰트 · 백업 정상", "Applied font · backup OK", "已应用字体 · 备份正常", "適用フォント · バックアップ正常", "Применённый шрифт · копия в порядке", "ฟอนต์ที่ใช้ · สำรองปกติ"},
      {"callout_font_ok_text", "%1$d개 파일이 임시 마운트 중이고 백업(%2$s)이 있어요. 소프트 리부팅하면 반영됩니다.", "%1$d files are temporarily mounted and a backup (%2$s) exists. Soft reboot to apply.", "有 %1$d 个文件正在临时挂载，并已备份（%2$s）。软重启后生效。", "%1$d 件のファイルが一時マウント中で、バックアップ（%2$s）があります。ソフトリブートすると反映されます。", "Файлов временно смонтировано: %1$d, есть резервная копия (%2$s). Мягкая перезагрузка применит изменения.", "มีไฟล์เมานต์ชั่วคราว %1$d ไฟล์ และมีสำรอง (%2$s) รีบูตแบบซอฟต์เพื่อให้มีผล"},
      {"callout_font_nobackup_title", "백업이 없어요", "No backup", "没有备份", "バックアップがありません", "Нет резервной копии", "ไม่มีสำรอง"},
      {"callout_font_nobackup_text", "%1$d개 파일이 마운트되어 있지만 저장된 폰트 사본이 없어 재적용·복구를 할 수 없어요. 폰트를 다시 적용해 주세요.", "%1$d files are mounted, but there is no saved font copy, so reapplying and restoring are not possible. Apply the font again.", "已挂载 %1$d 个文件，但没有已保存的字体副本，无法重新应用或恢复。请重新应用字体。", "%1$d 件のファイルがマウントされていますが、保存済みフォントのコピーがないため再適用・復元ができません。フォントを再度適用してください。", "Файлов смонтировано: %1$d, но сохранённой копии шрифта нет, поэтому повторное применение и восстановление невозможны. Примените шрифт снова.", "เมานต์ไว้ %1$d ไฟล์ แต่ไม่มีสำเนาฟอนต์ที่บันทึกไว้ จึงใช้อีกครั้งหรือคืนค่าไม่ได้ กรุณาใช้ฟอนต์อีกครั้ง"},
      {"callout_font_unmounted_title", "저장된 폰트가 아직 마운트되지 않았어요", "The saved font is not mounted yet", "已保存的字体尚未挂载", "保存済みフォントがまだマウントされていません", "Сохранённый шрифт ещё не смонтирован", "ยังไม่ได้เมานต์ฟอนต์ที่บันทึกไว้"},
      {"callout_font_unmounted_text", "백업(%1$s)이 있어요. [저장된 폰트 재적용]으로 다시 마운트할 수 있어요.", "A backup (%1$s) exists. You can mount it again with [Reapply saved font].", "有备份（%1$s）。可通过 [重新应用已保存字体] 重新挂载。", "バックアップ（%1$s）があります。[保存済みフォントを再適用] で再マウントできます。", "Есть резервная копия (%1$s). Её можно снова смонтировать через [Применить сохранённый шрифт снова].", "มีสำรอง (%1$s) ใช้ [ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง] เพื่อเมานต์ใหม่ได้"},
      {"callout_font_stock_title", "아직 적용한 폰트가 없어요", "No font applied yet", "尚未应用字体", "まだフォントを適用していません", "Шрифт ещё не применён", "ยังไม่ได้ใช้ฟอนต์"},
      {"callout_font_stock_text", "폰트를 고르고 [폰트 적용]을 누르면 여기에 현재 마운트와 백업 상태가 표시돼요.", "Choose a font and tap [Apply font] to see the current mount and backup status here.", "选择字体并点按 [应用字体]，这里会显示当前挂载和备份状态。", "フォントを選んで [フォントを適用] を押すと、ここに現在のマウントとバックアップ状態が表示されます。", "Выберите шрифт и нажмите [Применить шрифт] — здесь появится текущее состояние монтирования и копии.", "เลือกฟอนต์แล้วแตะ [ใช้ฟอนต์] สถานะการเมานต์และสำรองจะแสดงที่นี่"},
      {"callout_selinux_enforcing_title", "SELinux Enforcing (정상)", "SELinux Enforcing (OK)", "SELinux Enforcing（正常）", "SELinux Enforcing（正常）", "SELinux Enforcing (норма)", "SELinux Enforcing (ปกติ)"},
      {"callout_selinux_enforcing_text", "font.sh가 system_file 컨텍스트로 chcon한 뒤 마운트하므로 Enforcing에서도 동작해요.", "font.sh runs chcon with the system_file context before mounting, so it works under Enforcing too.", "font.sh 会先以 system_file 上下文执行 chcon 再挂载，因此在 Enforcing 下也能工作。", "font.sh が system_file コンテキストで chcon してからマウントするため、Enforcing でも動作します。", "font.sh выполняет chcon с контекстом system_file перед монтированием, поэтому работает и в Enforcing.", "font.sh ใช้ chcon บริบท system_file ก่อนเมานต์ จึงทำงานใน Enforcing ได้"},
      {"callout_selinux_permissive_title", "SELinux가 Permissive예요", "SELinux is Permissive", "SELinux 为 Permissive", "SELinux が Permissive です", "SELinux в режиме Permissive", "SELinux อยู่ในโหมด Permissive"},
      {"callout_selinux_permissive_text", "임시 마운트는 동작하지만 보안상 Enforcing 상태에서 쓰는 것을 권장해요.", "Temporary mounts work, but for security we recommend using Enforcing mode.", "临时挂载可以工作，但出于安全考虑建议在 Enforcing 状态下使用。", "一時マウントは動作しますが、セキュリティ上 Enforcing での使用を推奨します。", "Временное монтирование работает, но в целях безопасности рекомендуется использовать режим Enforcing.", "การเมานต์ชั่วคราวทำงานได้ แต่เพื่อความปลอดภัยแนะนำให้ใช้โหมด Enforcing"},
      {"callout_selinux_disabled_title", "SELinux가 꺼져 있어요", "SELinux is disabled", "SELinux 已关闭", "SELinux がオフになっています", "SELinux отключён", "SELinux ปิดอยู่"},
      {"callout_selinux_disabled_text", "SELinux가 Disabled 상태예요. 임시 마운트는 동작하지만 기기 설정을 확인해 주세요.", "SELinux is Disabled. Temporary mounts work, but please check the device settings.", "SELinux 处于 Disabled 状态。临时挂载可以工作，但请检查设备设置。", "SELinux が Disabled 状態です。一時マウントは動作しますが、端末の設定を確認してください。", "SELinux находится в состоянии Disabled. Временное монтирование работает, но проверьте настройки устройства.", "SELinux อยู่ในสถานะ Disabled การเมานต์ชั่วคราวทำงานได้ แต่กรุณาตรวจสอบการตั้งค่าอุปกรณ์"},
      {"callout_selinux_unknown_title", "SELinux 상태를 확인하지 못했어요", "Could not check SELinux status", "无法检查 SELinux 状态", "SELinux の状態を確認できませんでした", "Не удалось проверить состояние SELinux", "ตรวจสอบสถานะ SELinux ไม่ได้"},
      {"callout_selinux_unknown_text", "getenforce 결과를 읽지 못했어요. 임시 루팅과 무관하게 폰트 적용은 계속 진행할 수 있어요.", "Could not read the getenforce result. You can continue applying a font regardless of temporary root.", "无法读取 getenforce 结果。无论临时 root 与否，仍可继续应用字体。", "getenforce の結果を読み取れませんでした。一時 root とは関係なく、フォントの適用は続行できます。", "Не удалось прочитать результат getenforce. Применение шрифта можно продолжать независимо от временного root.", "อ่านผลลัพธ์ getenforce ไม่ได้ การใช้ฟอนต์ยังดำเนินต่อได้ไม่ว่ารูทชั่วคราวจะเป็นอย่างไร"},
      {"a11y_checking", ", 확인하는 중", ", checking", ", 检查中", ", 確認中", ", проверка", ", กำลังตรวจสอบ"},
      {"a11y_tap_recheck", ", 눌러서 다시 확인", ", tap to check again", ", 点按重新检查", ", タップして再確認", ", нажмите, чтобы проверить снова", ", แตะเพื่อตรวจสอบอีกครั้ง"},
      {"a11y_expanded", ", 펼쳐짐", ", expanded", ", 已展开", ", 展開済み", ", развёрнуто", ", ขยายแล้ว"},
      {"a11y_collapsed", ", 접힘", ", collapsed", ", 已折叠", ", 折りたたみ", ", свёрнуто", ", ย่อแล้ว"},
      {"err_unsupported_scope_arg", "지원하지 않는 적용 범위: %1$s", "Unsupported apply scope: %1$s", "不支持的应用范围：%1$s", "サポートされていない適用範囲: %1$s", "Неподдерживаемая область применения: %1$s", "ขอบเขตการใช้งานที่ไม่รองรับ: %1$s"},
      {"err_unsupported_scope", "지원하지 않는 적용 범위예요.", "This apply scope is not supported.", "不支持的应用范围。", "サポートされていない適用範囲です。", "Эта область применения не поддерживается.", "ขอบเขตการใช้งานนี้ไม่รองรับ"},
      {"err_select_font_first", "먼저 폰트 파일을 선택해 주세요.", "Choose a font file first.", "请先选择字体文件。", "先にフォントファイルを選択してください。", "Сначала выберите файл шрифта.", "กรุณาเลือกไฟล์ฟอนต์ก่อน"},
      {"err_no_korean_font", "이 폰트에는 한글이 없어요. '영문만'을 선택하거나 한글 폰트를 골라 주세요.", "This font has no Korean glyphs. Choose 'English only' or pick a Korean font.", "此字体不含韩文。请选择“仅英文”或换一个韩文字体。", "このフォントには韓国語がありません。「英語のみ」を選ぶか、韓国語フォントを選んでください。", "В этом шрифте нет корейских глифов. Выберите «Только английский» или шрифт с корейским.", "ฟอนต์นี้ไม่มีภาษาเกาหลี เลือก 'อังกฤษเท่านั้น' หรือเลือกฟอนต์ที่มีภาษาเกาหลี"},
      {"err_no_latin_font", "이 폰트에는 영문·숫자가 없어요. '한글만'을 선택하거나 영문 폰트를 골라 주세요.", "This font has no Latin letters or digits. Choose 'Korean only' or pick a Latin font.", "此字体不含英文和数字。请选择“仅韩文”或换一个英文字体。", "このフォントには英語・数字がありません。「韓国語のみ」を選ぶか、英語フォントを選んでください。", "В этом шрифте нет латиницы и цифр. Выберите «Только корейский» или шрифт с латиницей.", "ฟอนต์นี้ไม่มีภาษาอังกฤษและตัวเลข เลือก 'เกาหลีเท่านั้น' หรือเลือกฟอนต์ที่มีภาษาอังกฤษ"},
      {"err_font_not_found", "폰트 파일을 찾을 수 없어요.", "Font file not found.", "找不到字体文件。", "フォントファイルが見つかりません。", "Файл шрифта не найден.", "ไม่พบไฟล์ฟอนต์"},
      {"err_file_too_small", "파일이 너무 작아서 폰트로 볼 수 없어요.", "The file is too small to be a font.", "文件太小，无法作为字体。", "ファイルが小さすぎてフォントとして扱えません。", "Файл слишком мал, чтобы быть шрифтом.", "ไฟล์เล็กเกินไปที่จะเป็นฟอนต์"},
      {"err_ttc_unsupported", "TrueType 컬렉션(.ttc)은 지원하지 않아요. .ttf 또는 .otf 파일을 골라 주세요.", "TrueType collections (.ttc) are not supported. Choose a .ttf or .otf file.", "不支持 TrueType 集合（.ttc）。请选择 .ttf 或 .otf 文件。", "TrueType コレクション（.ttc）は非対応です。.ttf または .otf ファイルを選んでください。", "Коллекции TrueType (.ttc) не поддерживаются. Выберите файл .ttf или .otf.", "ไม่รองรับคอลเลกชัน TrueType (.ttc) กรุณาเลือกไฟล์ .ttf หรือ .otf"},
      {"err_not_ttf_otf", "TTF/OTF 폰트 파일이 아니거나 손상되었어요.", "It is not a TTF/OTF font file or it is damaged.", "不是 TTF/OTF 字体文件，或者已损坏。", "TTF/OTF フォントファイルではないか、破損しています。", "Это не файл шрифта TTF/OTF или он повреждён.", "ไม่ใช่ไฟล์ฟอนต์ TTF/OTF หรือไฟล์เสียหาย"},
      {"err_sfnt_structure", "SFNT 테이블 구조가 올바르지 않아요.", "The SFNT table structure is invalid.", "SFNT 表结构不正确。", "SFNT テーブル構造が正しくありません。", "Некорректная структура таблиц SFNT.", "โครงสร้างตาราง SFNT ไม่ถูกต้อง"},
      {"err_no_cmap", "폰트에 유효한 cmap 테이블이 없어요.", "The font has no valid cmap table.", "字体没有有效的 cmap 表。", "フォントに有効な cmap テーブルがありません。", "В шрифте нет допустимой таблицы cmap.", "ฟอนต์ไม่มีตาราง cmap ที่ถูกต้อง"},
      {"err_invalid_font_xml", "올바른 Android 폰트 XML이 아니에요.", "Not a valid Android font XML.", "不是有效的 Android 字体 XML。", "正しい Android フォント XML ではありません。", "Это не корректный XML шрифтов Android.", "ไม่ใช่ XML ฟอนต์ Android ที่ถูกต้อง"},
      {"err_invalid_korean_target", "올바르지 않은 한글 대상 폰트 파일명이에요.", "Invalid target file name for the Korean font.", "韩文目标字体文件名无效。", "韓国語対象のフォントファイル名が不正です。", "Недопустимое имя файла целевого корейского шрифта.", "ชื่อไฟล์ฟอนต์เป้าหมายภาษาเกาหลีไม่ถูกต้อง"},
      {"err_xml_no_ko_family", "폰트 XML에서 <family lang=\"ko\">를 찾지 못했어요.", "Could not find <family lang=\"ko\"> in the font XML.", "在字体 XML 中找不到 <family lang=\"ko\">。", "フォント XML に <family lang=\"ko\"> が見つかりません。", "Не удалось найти <family lang=\"ko\"> в XML шрифтов.", "ไม่พบ <family lang=\"ko\"> ใน XML ฟอนต์"},
      {"err_xml_lost_familyset", "패치한 폰트 XML이 <familyset> 구조를 잃었어요.", "The patched font XML lost its <familyset> structure.", "修补后的字体 XML 丢失了 <familyset> 结构。", "パッチしたフォント XML が <familyset> 構造を失いました。", "Исправленный XML шрифтов потерял структуру <familyset>.", "XML ฟอนต์ที่แพตช์แล้วสูญเสียโครงสร้าง <familyset>"},
      {"err_xml_dtd", "패치한 폰트 XML에 허용되지 않는 DTD/엔티티가 있어요.", "The patched font XML contains a disallowed DTD/entity.", "修补后的字体 XML 含有不允许的 DTD/实体。", "パッチしたフォント XML に許可されない DTD/エンティティがあります。", "Исправленный XML шрифтов содержит недопустимые DTD/сущности.", "XML ฟอนต์ที่แพตช์แล้วมี DTD/เอนทิตีที่ไม่อนุญาต"},
      {"err_xml_root_not_familyset", "패치한 폰트 XML의 루트가 <familyset>이 아니에요.", "The root of the patched font XML is not <familyset>.", "修补后的字体 XML 根元素不是 <familyset>。", "パッチしたフォント XML のルートが <familyset> ではありません。", "Корневой элемент исправленного XML шрифтов — не <familyset>.", "รากของ XML ฟอนต์ที่แพตช์แล้วไม่ใช่ <familyset>"},
      {"err_xml_broken", "패치한 폰트 XML 형식이 깨졌어요: %1$s", "The patched font XML is malformed: %1$s", "修补后的字体 XML 格式错误：%1$s", "パッチしたフォント XML の形式が壊れています: %1$s", "Исправленный XML шрифтов повреждён: %1$s", "รูปแบบ XML ฟอนต์ที่แพตช์แล้วเสียหาย: %1$s"},
      {"summary_axes_var_wght_ital", "가변 (wght, ital)", "Variable (wght, ital)", "可变 (wght, ital)", "可変 (wght, ital)", "Вариативный (wght, ital)", "ผันแปร (wght, ital)"},
      {"summary_axes_var_wght", "가변 (wght)", "Variable (wght)", "可变 (wght)", "可変 (wght)", "Вариативный (wght)", "ผันแปร (wght)"},
      {"summary_axes_var_ital", "가변 (ital)", "Variable (ital)", "可变 (ital)", "可変 (ital)", "Вариативный (ital)", "ผันแปร (ital)"},
      {"summary_axes_static", "정적", "Static", "静态", "静的", "Статичный", "คงที่"},
      {"summary_yes", "지원", "yes", "支持", "対応", "есть", "รองรับ"},
      {"summary_no", "없음", "no", "无", "なし", "нет", "ไม่มี"},
      {"summary_format", "%1$s · %2$s · 한글 %3$s · 영문 %4$s", "%1$s · %2$s · Korean %3$s · Latin %4$s", "%1$s · %2$s · 韩文 %3$s · 英文 %4$s", "%1$s · %2$s · 韓国語 %3$s · 英語 %4$s", "%1$s · %2$s · корейский %3$s · латиница %4$s", "%1$s · %2$s · เกาหลี %3$s · อังกฤษ %4$s"},
      {"repo_root_err_launch", "su 명령을 실행할 수 없어요. Shark-en으로 임시 루팅(KernelSU v3.3.1) 후 다시 시도하세요.", "Could not run the su command. Get temporary root with Shark-en (KernelSU v3.3.1) and try again.", "无法执行 su 命令。请用 Shark-en 临时 root（KernelSU v3.3.1）后重试。", "su コマンドを実行できません。Shark-en で一時 root（KernelSU v3.3.1）してから再試行してください。", "Не удалось выполнить команду su. Получите временный root через Shark-en (KernelSU v3.3.1) и повторите попытку.", "ไม่สามารถรันคำสั่ง su ได้ รูทชั่วคราวด้วย Shark-en (KernelSU v3.3.1) แล้วลองใหม่"},
      {"repo_root_err_timeout", "su 응답 시간이 초과됐어요. KernelSU 알림에서 PadFont의 su 요청을 허용했는지 확인하세요.", "su timed out. Check that you allowed PadFont's su request in the KernelSU notification.", "su 响应超时。请检查是否在 KernelSU 通知中允许了 PadFont 的 su 请求。", "su の応答がタイムアウトしました。KernelSU の通知で PadFont の su リクエストを許可したか確認してください。", "su не ответил вовремя. Проверьте, что разрешили su-запрос PadFont в уведомлении KernelSU.", "su หมดเวลาตอบสนอง ตรวจสอบว่าอนุญาตคำขอ su ของ PadFont ในการแจ้งเตือน KernelSU แล้วหรือยัง"},
      {"repo_root_err_denied", "su 권한이 거부되었거나 임시 루팅이 꺼져 있어요. Shark-en으로 임시 루팅 후 KernelSU에서 PadFont를 허용하세요.", "su was denied or temporary root is off. Get temporary root with Shark-en, then allow PadFont in KernelSU.", "su 权限被拒绝或临时 root 已关闭。请用 Shark-en 临时 root 后在 KernelSU 中允许 PadFont。", "su 権限が拒否されたか、一時 root がオフです。Shark-en で一時 root 後、KernelSU で PadFont を許可してください。", "В su отказано или временный root отключён. Получите временный root через Shark-en и разрешите PadFont в KernelSU.", "สิทธิ์ su ถูกปฏิเสธหรือรูทชั่วคราวปิดอยู่ รูทชั่วคราวด้วย Shark-en แล้วอนุญาต PadFont ใน KernelSU"},
      {"repo_font_missing", "폰트 파일을 찾을 수 없어요. 파일을 다시 선택해 주세요.", "Font file not found. Please choose the file again.", "找不到字体文件。请重新选择文件。", "フォントファイルが見つかりません。ファイルを選び直してください。", "Файл шрифта не найден. Выберите файл снова.", "ไม่พบไฟล์ฟอนต์ กรุณาเลือกไฟล์อีกครั้ง"},
      {"repo_prep_failed", "준비 단계 실패: %1$s", "Preparation failed: %1$s", "准备阶段失败：%1$s", "準備段階に失敗: %1$s", "Ошибка подготовки: %1$s", "ขั้นเตรียมการล้มเหลว: %1$s"},
      {"repo_targets_missing", "기기에서 대상 폰트 파일(/system/fonts/*.ttf)을 찾지 못했어요. 임시 루팅과 nsenter 상태를 확인해 주세요.", "No target font files (/system/fonts/*.ttf) were found on the device. Check temporary root and nsenter.", "在设备上找不到目标字体文件（/system/fonts/*.ttf）。请检查临时 root 和 nsenter 状态。", "端末にターゲットフォントファイル（/system/fonts/*.ttf）が見つかりません。一時 root と nsenter の状態を確認してください。", "На устройстве не найдены целевые файлы шрифтов (/system/fonts/*.ttf). Проверьте временный root и nsenter.", "ไม่พบไฟล์ฟอนต์เป้าหมาย (/system/fonts/*.ttf) ในเครื่อง ตรวจสอบรูทชั่วคราวและ nsenter"},
      {"repo_scope_target_missing", "이 적용 범위에 사용할 폰트 대상 파일을 기기에서 찾지 못했어요.", "No target font file usable for this scope was found on the device.", "在设备上找不到可用于此应用范围的字体目标文件。", "この適用範囲に使える対象フォントファイルが端末に見つかりません。", "На устройстве не найден целевой файл шрифта для этой области применения.", "ไม่พบไฟล์ฟอนต์เป้าหมายที่ใช้กับขอบเขตนี้ในเครื่อง"},
      {"repo_xml_patch_failed", "폰트 XML 패치 실패 (%1$s): %2$s", "Font XML patch failed (%1$s): %2$s", "字体 XML 修补失败（%1$s）：%2$s", "フォント XML パッチ失敗 (%1$s): %2$s", "Не удалось пропатчить XML шрифтов (%1$s): %2$s", "แพตช์ XML ฟอนต์ล้มเหลว (%1$s): %2$s"},
      {"repo_xml_read_failed", "기기에서 ColorOS 폰트 XML을 읽지 못했어요. 임시 루팅과 nsenter 상태를 확인해 주세요.", "Could not read the ColorOS font XMLs from the device. Check temporary root and nsenter.", "无法从设备读取 ColorOS 字体 XML。请检查临时 root 和 nsenter 状态。", "端末から ColorOS フォント XML を読み取れませんでした。一時 root と nsenter の状態を確認してください。", "Не удалось прочитать XML шрифтов ColorOS с устройства. Проверьте временный root и nsenter.", "อ่าน XML ฟอนต์ ColorOS จากเครื่องไม่ได้ ตรวจสอบรูทชั่วคราวและ nsenter"},
      {"repo_scope_mount_missing", "이 적용 범위에 마운트할 폰트 대상 파일이 없어요.", "There is no target font file to mount for this scope.", "此应用范围没有可挂载的字体目标文件。", "この適用範囲にマウントする対象フォントファイルがありません。", "Для этой области применения нет целевого файла шрифта для монтирования.", "ไม่มีไฟล์ฟอนต์เป้าหมายให้เมานต์สำหรับขอบเขตนี้"},
      {"repo_xml_stage_failed", "XML 준비 실패 (%1$s): %2$s", "XML staging failed (%1$s): %2$s", "XML 准备失败（%1$s）：%2$s", "XML 準備失敗 (%1$s): %2$s", "Ошибка подготовки XML (%1$s): %2$s", "เตรียม XML ล้มเหลว (%1$s): %2$s"},
      {"repo_mount_list_stage_failed", "마운트 목록 준비 실패: %1$s", "Staging the mount list failed: %1$s", "准备挂载列表失败：%1$s", "マウントリストの準備失敗: %1$s", "Ошибка подготовки списка монтирований: %1$s", "เตรียมรายการเมานต์ล้มเหลว: %1$s"},
      {"repo_mount_apply_failed", "마운트 적용 실패: %1$s", "Applying the mounts failed: %1$s", "应用挂载失败：%1$s", "マウント適用失敗: %1$s", "Ошибка применения монтирований: %1$s", "ใช้การเมานต์ล้มเหลว: %1$s"},
      {"repo_meta_save_failed", "메타 저장 실패: %1$s", "Saving metadata failed: %1$s", "保存元数据失败：%1$s", "メタ保存失敗: %1$s", "Ошибка сохранения метаданных: %1$s", "บันทึกเมตาดาต้าล้มเหลว: %1$s"},
      {"repo_mount_list_save_failed", "마운트 목록 저장 실패: %1$s", "Saving the mount list failed: %1$s", "保存挂载列表失败：%1$s", "マウントリスト保存失敗: %1$s", "Ошибка сохранения списка монтирований: %1$s", "บันทึกรายการเมานต์ล้มเหลว: %1$s"},
      {"repo_commit_unmount_failed", "새 임시 마운트 해제 실패: %1$s", "Failed to unmount the new temporary mounts: %1$s", "解除新的临时挂载失败：%1$s", "新しい一時マウントの解除に失敗: %1$s", "Не удалось снять новые временные монтирования: %1$s", "ยกเลิกการเมานต์ชั่วคราวชุดใหม่ล้มเหลว: %1$s"},
      {"repo_commit_move_failed", "저장 파일 이동 실패: %1$s", "Moving the saved files failed: %1$s", "移动保存文件失败：%1$s", "保存ファイルの移動に失敗: %1$s", "Не удалось переместить сохранённые файлы: %1$s", "ย้ายไฟล์ที่บันทึกไว้ล้มเหลว: %1$s"},
      {"repo_final_apply_failed", "저장 파일은 정식 위치에 보관했지만 마지막 마운트 적용 실패: %1$s\n[저장된 폰트 재적용]을 눌러 다시 시도해 보세요.", "The files were saved in their final location, but the final mount apply failed: %1$s\nTap [Reapply saved font] to try again.", "文件已保存到最终位置，但最后的挂载应用失败：%1$s\n请点按 [重新应用已保存字体] 重试。", "ファイルは正式な場所に保存しましたが、最後のマウント適用に失敗しました: %1$s\n[保存済みフォントを再適用] を押して再試行してください。", "Файлы сохранены в окончательном месте, но последнее применение монтирований не удалось: %1$s\nНажмите [Применить сохранённый шрифт снова], чтобы повторить.", "บันทึกไฟล์ไว้ในที่สุดท้ายแล้ว แต่การเมานต์ครั้งสุดท้ายล้มเหลว: %1$s\nแตะ [ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง] เพื่อลองใหม่"},
      {"repo_applied", "폰트를 준비하고 %1$d개 파일을 임시 마운트했어요. 소프트 리부팅하면 모든 앱에 적용됩니다.", "Prepared the font and temporarily mounted %1$d files. Soft reboot to apply it to all apps.", "已准备字体并临时挂载 %1$d 个文件。软重启后会对所有应用生效。", "フォントを準備し、%1$d 件のファイルを一時マウントしました。ソフトリブートするとすべてのアプリに反映されます。", "Шрифт подготовлен, временно смонтировано файлов: %1$d. После мягкой перезагрузки он применится ко всем приложениям.", "เตรียมฟอนต์และเมานต์ชั่วคราว %1$d ไฟล์แล้ว รีบูตแบบซอฟต์เพื่อให้มีผลกับทุกแอป"},
      {"repo_rollback_ok", "\n이전에 적용하던 폰트 설정으로 되돌렸어요(%1$d개 마운트).", "\nRolled back to the previously applied font setting (%1$d mounts).", "\n已回退到之前应用的字体设置（%1$d 个挂载）。", "\n以前適用していたフォント設定に戻しました（%1$d 件マウント）。", "\nВозвращено к ранее применённым настройкам шрифта (монтирований: %1$d).", "\nย้อนกลับเป็นการตั้งค่าฟอนต์ที่ใช้ก่อนหน้าแล้ว (เมานต์ %1$d รายการ)"},
      {"repo_rollback_failed", "\n이전 폰트 설정으로 되돌리지 못했어요. [저장된 폰트 재적용]을 눌러 보세요.", "\nCould not roll back to the previous font setting. Try tapping [Reapply saved font].", "\n无法回退到之前的字体设置。请尝试点按 [重新应用已保存字体]。", "\n以前のフォント設定に戻せませんでした。[保存済みフォントを再適用] を押してみてください。", "\nНе удалось вернуться к предыдущим настройкам шрифта. Попробуйте нажать [Применить сохранённый шрифт снова].", "\nย้อนกลับเป็นการตั้งค่าฟอนต์ก่อนหน้าไม่ได้ ลองแตะ [ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง]"},
      {"repo_reapply_failed", "재적용 실패: %1$s", "Reapply failed: %1$s", "重新应用失败：%1$s", "再適用失敗: %1$s", "Ошибка повторного применения: %1$s", "ใช้อีกครั้งล้มเหลว: %1$s"},
      {"repo_reapplied", "저장된 폰트를 다시 마운트했어요(%1$d개). 소프트 리부팅하면 적용됩니다.", "Remounted the saved font (%1$d). Soft reboot to apply it.", "已重新挂载已保存的字体（%1$d 个）。软重启后生效。", "保存済みフォントを再マウントしました（%1$d 件）。ソフトリブートすると反映されます。", "Сохранённый шрифт снова смонтирован (%1$d). После мягкой перезагрузки он применится.", "เมานต์ฟอนต์ที่บันทึกไว้ใหม่แล้ว (%1$d) รีบูตแบบซอฟต์เพื่อให้มีผล"},
      {"repo_restore_failed", "복구 실패: %1$s", "Restore failed: %1$s", "恢复失败：%1$s", "復元失敗: %1$s", "Ошибка восстановления: %1$s", "คืนค่าล้มเหลว: %1$s"},
      {"repo_restored_deleted", "순정 폰트로 복구했어요. 소프트 리부팅하면 모든 앱이 순정 폰트로 돌아갑니다.", "Restored the stock font. Soft reboot and all apps return to the stock font.", "已恢复原厂字体。软重启后所有应用恢复原厂字体。", "純正フォントに復元しました。ソフトリブートするとすべてのアプリが純正フォントに戻ります。", "Стандартный шрифт восстановлен. После мягкой перезагрузки все приложения вернутся к нему.", "คืนค่าเป็นฟอนต์เดิมแล้ว รีบูตแบบซอฟต์แล้วทุกแอปจะกลับเป็นฟอนต์เดิม"},
      {"repo_restored_unmount", "임시 마운트를 해제했어요. 소프트 리부팅하면 순정 폰트로 돌아갑니다.", "Temporary mounts removed. Soft reboot to return to the stock font.", "已解除临时挂载。软重启后恢复原厂字体。", "一時マウントを解除しました。ソフトリブートすると純正フォントに戻ります。", "Временные монтирования сняты. После мягкой перезагрузки вернётся стандартный шрифт.", "ยกเลิกการเมานต์ชั่วคราวแล้ว รีบูตแบบซอฟต์แล้วจะกลับเป็นฟอนต์เดิม"},
      {"repo_reboot_started", "소프트 리부팅을 시작했어요.", "Soft reboot started.", "已开始软重启。", "ソフトリブートを開始しました。", "Мягкая перезагрузка запущена.", "เริ่มรีบูตแบบซอฟต์แล้ว"},
      {"repo_reboot_failed", "소프트 리부팅 실패: %1$s", "Soft reboot failed: %1$s", "软重启失败：%1$s", "ソフトリブート失敗: %1$s", "Ошибка мягкой перезагрузки: %1$s", "รีบูตแบบซอฟต์ล้มเหลว: %1$s"},
      {"repo_restore_step_failed", "이전 임시 마운트 해제 실패 (restore exit %1$s)", "Failed to remove previous temporary mounts (restore exit %1$s)", "解除之前的临时挂载失败（restore exit %1$s）", "以前の一時マウントの解除に失敗 (restore exit %1$s)", "Не удалось снять предыдущие временные монтирования (restore exit %1$s)", "ยกเลิกการเมานต์ชั่วคราวก่อนหน้าล้มเหลว (restore exit %1$s)"},
      {"repo_no_saved_font", "저장된 폰트가 없어요.", "No saved font.", "没有已保存的字体。", "保存済みフォントがありません。", "Сохранённого шрифта нет.", "ไม่มีฟอนต์ที่บันทึกไว้"},
      {"cmd_launch_failed", "명령을 실행할 수 없어요.", "Could not run the command.", "无法执行命令。", "コマンドを実行できません。", "Не удалось выполнить команду.", "ไม่สามารถรันคำสั่งได้"},
      {"cmd_timeout", "명령이 응답하지 않아 시간 초과로 중단했어요.", "The command did not respond and was stopped after a timeout.", "命令无响应，已超时中止。", "コマンドが応答しないためタイムアウトで中断しました。", "Команда не отвечает, выполнение прервано по тайм-ауту.", "คำสั่งไม่ตอบสนอง จึงหยุดเพราะหมดเวลา"},
      {"tab_home", "홈", "Home", "主页", "ホーム", "Главная", "หน้าแรก"},
      {"tab_settings", "설정", "Settings", "设置", "設定", "Настройки", "ตั้งค่า"},
      {"tab_guide", "가이드", "Guide", "指南", "ガイド", "Руководство", "คู่มือ"},
      {"settings_overline", "SETTINGS", "SETTINGS", "设置", "設定", "НАСТРОЙКИ", "ตั้งค่า"},
      {"settings_title", "설정", "Settings", "设置", "設定", "Настройки", "ตั้งค่า"},
      {"settings_summary", "테마, 언어, 앱 아이콘, 업데이트, Liquid Glass 투명도를 여기서 바꿔요.", "Change the theme, language, app icon, updates and Liquid Glass transparency here.", "在这里更改主题、语言、应用图标、更新和 Liquid Glass 透明度。", "テーマ・言語・アプリアイコン・アップデート・Liquid Glass の透明度はここで変えられます。", "Здесь меняются тема, язык, значок приложения, обновления и прозрачность Liquid Glass.", "เปลี่ยนธีม ภาษา ไอคอนแอป การอัปเดต และความโปร่งใสของ Liquid Glass ได้ที่นี่"},
      {"theme_title", "테마", "Theme", "主题", "テーマ", "Тема", "ธีม"},
      {"theme_summary", "다크 모드가 기본이에요. 라이트·다크를 직접 고르거나, 기기의 다크 모드 설정을 따라가는 자동을 선택할 수 있어요.", "Dark is the default. Pick light or dark yourself, or choose Auto to follow the device's dark-mode setting.", "默认为深色模式。可以手动选择浅色或深色，也可以选择跟随设备深色模式设置的自动。", "ダークモードが既定です。ライト・ダークを自分で選ぶか、端末のダークモード設定に従う自動を選べます。", "По умолчанию включена тёмная тема. Выберите светлую или тёмную сами либо «Авто», чтобы следовать настройке тёмной темы устройства.", "ค่าเริ่มต้นคือโหมดมืด เลือกสว่างหรือมืดเองได้ หรือเลือกอัตโนมัติเพื่อตามการตั้งค่าโหมดมืดของอุปกรณ์"},
      {"theme_auto", "자동 (시스템)", "Auto (system)", "自动（系统）", "自動（システム）", "Авто (система)", "อัตโนมัติ (ระบบ)"},
      {"theme_auto_hint", "자동은 기기의 다크 모드 설정을 따라가고, 시스템이 바뀌면 화면·유리 효과·하단 메뉴·상태바 아이콘 색도 함께 바뀌어요.", "Auto follows the device's dark-mode setting; when the system flips, the screen, glass effect, bottom dock and status-bar icons switch with it.", "自动跟随设备的深色模式设置；系统切换时，界面、玻璃效果、底部菜单和状态栏图标会一起切换。", "自動は端末のダークモード設定に従い、システムが切り替わると画面・ガラス効果・下部メニュー・ステータスバーの色も一緒に変わります。", "«Авто» следует настройке тёмной темы устройства: при смене системного режима меняются экран, эффект стекла, нижняя панель и значки строки состояния.", "อัตโนมัติจะตามการตั้งค่าโหมดมืดของอุปกรณ์ เมื่อระบบเปลี่ยน หน้าจอ เอฟเฟกต์กระจก เมนูล่าง และแถบสถานะจะเปลี่ยนตามด้วย"},
      {"theme_dark", "다크", "Dark", "深色", "ダーク", "Тёмная", "มืด"},
      {"theme_light", "라이트", "Light", "浅色", "ライト", "Светлая", "สว่าง"},
      {"glass_title", "Liquid Glass 투명도", "Liquid Glass transparency", "Liquid Glass 透明度", "Liquid Glass の透明度", "Прозрачность Liquid Glass", "ความโปร่งใสของ Liquid Glass"},
      {"glass_summary", "하단 바와 카드의 유리를 각각 0~100% 슬라이더로 세밀하게 조절해요.", "Fine-tune the dock and card glass separately with two sliders (0–100%).", "用两个 0~100% 滑块分别精细调节底部栏和卡片的玻璃透明度。", "下部バーとカードのガラスをそれぞれ 0〜100% のスライダーで細かく調整します。", "Точно настраивайте стекло нижней панели и карточек отдельно двумя ползунками 0–100%.", "ปรับกระจกของแถบล่างและการ์ดแยกกันอย่างละเอียดด้วยแถบเลื่อน 0–100% สองแถบ"},
      {"glass_slider_desc", "Liquid Glass 투명도 슬라이더, 0% 가장 진하고 불투명, 100% 완전 투명", "Liquid Glass transparency slider, 0% = most opaque, 100% = fully clear", "Liquid Glass 透明度滑块，0% 最不透明，100% 完全透明", "Liquid Glass 透明度スライダー、0% 最も濃く不透明、100% 完全に透明", "Ползунок прозрачности Liquid Glass: 0% — наиболее плотный, 100% — полностью прозрачный", "แถบเลื่อนความโปร่งใส Liquid Glass 0% ทึบที่สุด 100% โปร่งใสเต็มที่"},
      {"glass_slider_hint", "0%는 가장 진하고 불투명, 100%는 가장 맑고 투명해요. 드래그하면 바로 반영·저장돼요.", "0% = densest and most opaque, 100% = clearest and most transparent. Dragging applies and saves immediately.", "0% 最浓且不透明，100% 最清透。拖动时立即生效并保存。", "0% は最も濃く不透明、100% は最も澄んで透明です。ドラッグすると即座に反映・保存されます。", "0% — самый плотный и непрозрачный, 100% — самый прозрачный. Перетаскивание сразу применяет и сохраняет значение.", "0% ทึบที่สุด 100% โปร่งใสที่สุด ลากแล้วมีผลและบันทึกทันที"},
      {"glass_value", "%1$d%%", "%1$d%%", "%1$d%%", "%1$d%%", "%1$d%%", "%1$d%%"},
      {"glass_clear", "맑게", "Clear", "通透", "クリア", "Прозрачный", "ใส"},
      {"glass_medium", "보통", "Medium", "适中", "標準", "Средний", "กลาง"},
      {"glass_dock_title", "하단 바 투명도", "Dock transparency", "底部栏透明度", "下部バーの透明度", "Прозрачность нижней панели", "ความโปร่งใสของแถบล่าง"},
      {"glass_dock_summary", "하단 플로팅 캡슐 바와 선택 표시에만 적용돼요. 카드는 이 값과 따로 움직여요.", "Applies only to the floating bottom capsule bar and its selection indicator. Cards change independently.", "仅应用于底部悬浮胶囊栏和选择指示器，卡片独立变化。", "下部のフローティングカプセルバーと選択インジケーターだけに適用されます。カードは別々に変わります。", "Применяется только к нижней плавающей капсульной панели и индикатору выбора. Карточки меняются отдельно.", "ใช้กับแถบแคปซูลลอยด้านล่างและตัวบอกการเลือกเท่านั้น การ์ดจะเปลี่ยนแยกกัน"},
      {"glass_dock_scope", "하단 바 (캡슐 + 선택 표시)", "Bottom bar (capsule + indicator)", "底部栏（胶囊 + 指示器）", "下部バー（カプセル＋インジケーター）", "Нижняя панель (капсула + индикатор)", "แถบล่าง (แคปซูล + ตัวบอก)"},
      {"glass_dock_slider_desc", "하단 바 투명도 슬라이더, 0% 불투명, 100% 완전 투명", "Dock transparency slider, 0% = opaque, 100% = fully clear", "底部栏透明度滑块，0% 不透明，100% 完全透明", "下部バーの透明度スライダー、0% 不透明、100% 完全に透明", "Ползунок прозрачности нижней панели: 0% непрозрачно, 100% полностью прозрачно", "แถบเลื่อนความโปร่งใสของแถบล่าง 0% ทึบ 100% โปร่งใสเต็มที่"},
      {"glass_dock_hint", "0%는 불투명, 100%는 완전히 맑은 유리예요(뒤 배경이 그대로 비쳐요). 드래그하면 바로 반영·저장돼요.", "0% = opaque, 100% = completely clear glass (the content behind shows through). Dragging applies and saves immediately.", "0% 不透明，100% 为完全清透的玻璃（后方内容直接透出）。拖动时立即生效并保存。", "0% は不透明、100% は完全に澄んだガラスです（後ろがそのまま透けます）。ドラッグすると即座に反映・保存されます。", "0% — непрозрачно, 100% — полностью прозрачное стекло (содержимое позади видно насквозь). Перетаскивание сразу применяет и сохраняет значение.", "0% ทึบ 100% กระจกใสสนิท (มองเห็นเนื้อหาด้านหลังทะลุ) ลากแล้วมีผลและบันทึกทันที"},
      {"glass_card_title", "카드 투명도", "Card transparency", "卡片透明度", "カードの透明度", "Прозрачность карточек", "ความโปร่งใสของการ์ด"},
      {"glass_card_summary", "카드 표면에만 적용돼요. 하단 바는 이 값과 따로 움직여요.", "Applies only to card surfaces. The bottom bar changes independently.", "仅应用于卡片表面，底部栏独立变化。", "カードの表面だけに適用されます。下部バーは別々に変わります。", "Применяется только к поверхности карточек. Нижняя панель меняется отдельно.", "ใช้กับพื้นผิวการ์ดเท่านั้น แถบล่างจะเปลี่ยนแยกกัน"},
      {"glass_card_scope", "카드 표면", "Card surface", "卡片表面", "カード表面", "Поверхность карточек", "พื้นผิวการ์ด"},
      {"glass_card_slider_desc", "카드 투명도 슬라이더, 0% 불투명, 100% 완전 투명", "Card transparency slider, 0% = opaque, 100% = fully clear", "卡片透明度滑块，0% 不透明，100% 完全透明", "カードの透明度スライダー、0% 不透明、100% 完全に透明", "Ползунок прозрачности карточек: 0% непрозрачно, 100% полностью прозрачно", "แถบเลื่อนความโปร่งใสของการ์ด 0% ทึบ 100% โปร่งใสเต็มที่"},
      {"glass_card_hint", "0%는 선명한 불투명 카드, 100%는 완전히 맑은 유리예요. 기본값은 읽기 편한 20%예요.", "0% = crisp opaque card, 100% = completely clear glass. The default is a readable 20%.", "0% 为清晰不透明的卡片，100% 为完全清透的玻璃。默认值为易读的 20%。", "0% は鮮明で不透明なカード、100% は完全に澄んだガラスです。既定値は読みやすい 20% です。", "0% — чёткая непрозрачная карточка, 100% — полностью прозрачное стекло. По умолчанию — удобные для чтения 20%.", "0% การ์ดทึบคมชัด 100% กระจกใสสนิท ค่าเริ่มต้นคือ 20% ที่อ่านง่าย"},
      {"glass_end_min", "0% · 불투명", "0% · opaque", "0% · 不透明", "0% · 不透明", "0% · непрозрачно", "0% · ทึบ"},
      {"glass_end_max", "100% · 완전 투명", "100% · fully clear", "100% · 完全透明", "100% · 完全に透明", "100% · полностью прозрачно", "100% · โปร่งใสเต็มที่"},
      {"glass_dense", "진하게", "Dense", "浓郁", "濃いめ", "Плотный", "ทึบ"},
      {"update_overline", "UPDATE", "UPDATE", "更新", "アップデート", "ОБНОВЛЕНИЕ", "อัปเดต"},
      {"update_title", "업데이트", "Updates", "更新", "アップデート", "Обновления", "การอัปเดต"},
      {"update_summary", "GitHub 정식 릴리스의 새 버전을 확인하고, SHA-256 검증을 거쳐 앱 안에서 바로 설치할 수 있어요.", "Check GitHub's official latest release and install a new version right in the app after SHA-256 verification.", "检查 GitHub 正式版本的新版本，经过 SHA-256 校验后可直接在应用内安装。", "GitHub 公式リリースの新しいバージョンを確認し、SHA-256 検証を経てアプリ内からそのままインストールできます。", "Проверяйте новые версии официальных релизов GitHub и устанавливайте их прямо в приложении после проверки SHA-256.", "ตรวจสอบเวอร์ชันใหม่จากรีลีสทางการบน GitHub แล้วติดตั้งในแอปได้ทันทีหลังตรวจสอบ SHA-256"},
      {"update_launch_popup", "실행 시 업데이트 알림 팝업", "Update popup on launch", "启动时弹出更新通知", "起動時にアップデート通知をポップアップ", "Показывать окно обновления при запуске", "แสดงป๊อปอัปแจ้งอัปเดตเมื่อเปิดแอป"},
      {"update_launch_popup_desc", "켜면 앱을 열 때마다 새 버전을 확인하고, 있으면 바로 팝업으로 알려줘요. 끄면 자동 팝업 없이 [지금 업데이트 확인]으로만 확인해요.", "When on, the app checks every time it opens and pops up right away if a new version exists. When off, there is no automatic popup; use [Check for updates now].", "开启后每次打开应用都会检查新版本，有新版本时立即弹窗通知。关闭后不会自动弹窗，只能用 [立即检查更新] 手动检查。", "オンにするとアプリを開くたびに新しいバージョンを確認し、あればすぐにポップアップで知らせます。オフにすると自動ポップアップはなく [今すぐアップデートを確認] でのみ確認します。", "Если включено, при каждом открытии приложения проверяется новая версия и сразу показывается окно обновления. Если выключено, автоматического окна нет — проверяйте кнопкой [Проверить обновления сейчас].", "เมื่อเปิด แอปจะตรวจสอบเวอร์ชันใหม่ทุกครั้งที่เปิด และแสดงป๊อปอัปทันทีหากมีเวอร์ชันใหม่ เมื่อปิดจะไม่มีการแสดงป๊อปอัปอัตโนมัติ ใช้ [ตรวจสอบอัปเดตตอนนี้] เพื่อตรวจสอบเอง"},
      {"update_auto", "앱을 열 때 하루 한 번 자동으로 확인", "Check automatically once a day when the app opens", "应用打开时每天自动检查一次", "アプリを開いたときに 1 日 1 回自動確認", "Проверять автоматически раз в день при открытии приложения", "ตรวจสอบอัตโนมัติวันละครั้งเมื่อเปิดแอป"},
      {"update_check_now", "지금 업데이트 확인", "Check for updates now", "立即检查更新", "今すぐアップデートを確認", "Проверить обновления сейчас", "ตรวจสอบอัปเดตตอนนี้"},
      {"update_checking", "업데이트를 확인하는 중…", "Checking for updates…", "正在检查更新…", "アップデートを確認中…", "Проверка обновлений…", "กำลังตรวจสอบอัปเดต…"},
      {"update_current", "현재 버전: %1$s", "Current version: %1$s", "当前版本：%1$s", "現在のバージョン: %1$s", "Текущая версия: %1$s", "เวอร์ชันปัจจุบัน: %1$s"},
      {"update_last_checked", "마지막 확인: %1$s", "Last checked: %1$s", "上次检查：%1$s", "最終確認: %1$s", "Последняя проверка: %1$s", "ตรวจสอบล่าสุด: %1$s"},
      {"update_never_checked", "아직 업데이트를 확인하지 않았어요.", "No update check has run yet.", "尚未检查更新。", "まだアップデートを確認していません。", "Обновления ещё не проверялись.", "ยังไม่ได้ตรวจสอบอัปเดต"},
      {"update_up_to_date", "최신 버전(v%1$s)을 쓰고 있어요.", "You are on the latest version (v%1$s).", "正在使用最新版本（v%1$s）。", "最新バージョン（v%1$s）を使っています。", "У вас последняя версия (v%1$s).", "คุณใช้เวอร์ชันล่าสุด (v%1$s) อยู่"},
      {"update_available_status", "새 버전 v%1$s이 있어요. 아래 설치 버튼이나 [업데이트]를 눌러 설치하세요.", "A new version v%1$s is available. Use the install button below or tap [Update] to install it.", "有新版本 v%1$s。请使用下方的安装按钮或点按 [更新] 安装。", "新しいバージョン v%1$s があります。下のインストールボタンか [アップデート] を押してインストールしてください。", "Доступна новая версия v%1$s. Нажмите кнопку установки ниже или [Обновить].", "มีเวอร์ชันใหม่ v%1$s ใช้ปุ่มติดตั้งด้านล่างหรือแตะ [อัปเดต] เพื่อติดตั้ง"},
      {"update_install_button", "%1$s 업데이트 설치", "Install update %1$s", "安装更新 %1$s", "%1$s アップデートをインストール", "Установить обновление %1$s", "ติดตั้งอัปเดต %1$s"},
      {"update_close", "닫기", "Close", "关闭", "閉じる", "Закрыть", "ปิด"},
      {"update_open_release_page", "릴리스 페이지 열기", "Open release page", "打开版本发布页", "リリースページを開く", "Открыть страницу релиза", "เปิดหน้ารีลีส"},
      {"update_blocked_title", "업데이트를 설치할 수 없어요", "Can't install this update", "无法安装此更新", "このアップデートをインストールできません", "Не удаётся установить обновление", "ติดตั้งอัปเดตนี้ไม่ได้"},
      {"update_sig_mismatch_text", "설치된 PadFont와 내려받은 APK의 서명 키가 달라 안드로이드가 덮어쓰기 설치를 거부해요(예: 2026-12-25 01:05 KST에 다른 서명 키로 올라갔던 v1.0). 이 경우 순정 복구 → 소프트 리부팅으로 폰트를 되돌린 뒤, 설정에서 PadFont를 삭제하고 릴리스 페이지의 새 APK를 설치해 주세요. 다시 설치하면 KernelSU 권한을 다시 허용해야 해요.", "The installed PadFont and the downloaded APK are signed with different keys, so Android refuses to install over the existing app (for example the mis-signed v1.0 from 2026-12-25 01:05 KST). Restore stock → soft reboot to undo the font, uninstall PadFont in Settings, then install the new APK from the release page. Allow KernelSU again after reinstalling.", "已安装的 PadFont 与下载的 APK 签名密钥不同，Android 会拒绝覆盖安装（例如 2026-12-25 01:05 KST 用其他密钥发布的 v1.0）。请先恢复原厂字体 → 软重启，在设置中卸载 PadFont，再从版本发布页安装新的 APK。重新安装后需要再次允许 KernelSU 权限。", "インストール済みの PadFont とダウンロードした APK の署名キーが異なるため、Android が上書きインストールを拒否します（例: 2026-12-25 01:05 KST に別の署名キーで公開された v1.0）。この場合は純正復元 → ソフトリブートでフォントを戻し、設定から PadFont をアンインストールしてから、リリースページの新しい APK をインストールしてください。再インストール後は KernelSU 権限を再度許可する必要があります。", "Установленный PadFont и скачанный APK подписаны разными ключами, поэтому Android отказывается устанавливать поверх (например, v1.0 от 2026-12-25 01:05 KST, подписанная другим ключом). Сначала выполните возврат к исходному шрифту → мягкую перезагрузку, затем удалите PadFont в настройках и установите новый APK со страницы релиза. После переустановки снова разрешите KernelSU.", "PadFont ที่ติดตั้งอยู่กับ APK ที่ดาวน์โหลดมาใช้คีย์เซ็นชื่อคนละตัว Android จึงปฏิเสธการติดตั้งทับ (เช่น v1.0 จาก 2026-12-25 01:05 KST ที่ใช้คีย์อื่น) กรุณาคืนค่าเดิม → รีบูตแบบซอฟต์เพื่อคืนฟอนต์ ลบ PadFont ในการตั้งค่า แล้วติดตั้ง APK ใหม่จากหน้ารีลีส หลังติดตั้งซ้ำต้องอนุญาตสิทธิ์ KernelSU อีกครั้ง"},
      {"update_sig_mismatch_status", "서명 키가 달라 덮어쓰기 설치가 거부돼요. 안내를 확인해 주세요.", "Signing key mismatch — the update cannot be installed over this app. See the dialog.", "签名密钥不一致，无法覆盖安装。请查看提示。", "署名キーが異なるため上書きインストールが拒否されます。案内を確認してください。", "Ключи подписи не совпадают — обновление нельзя установить поверх приложения. Смотрите подсказку.", "คีย์เซ็นชื่อไม่ตรงกัน จึงติดตั้งทับไม่ได้ กรุณาดูคำแนะนำ"},
      {"update_downgrade_text", "내려받은 APK의 버전 코드가 지금 설치된 PadFont보다 낮아 안드로이드가 다운그레이드 설치를 거부해요. 릴리스 페이지에서 최신 APK를 다시 받아 주세요.", "The downloaded APK has a lower version code than the installed PadFont, so Android refuses a downgrade. Download the latest APK again from the release page.", "下载的 APK 版本代码低于已安装的 PadFont，Android 会拒绝降级安装。请从版本发布页重新下载最新的 APK。", "ダウンロードした APK のバージョンコードがインストール済みの PadFont より低く、Android がダウングレードを拒否します。リリースページから最新の APK をもう一度ダウンロードしてください。", "Версия (versionCode) скачанного APK ниже установленного PadFont, поэтому Android не разрешает понижение. Скачайте последний APK заново со страницы релиза.", "รหัสเวอร์ชันของ APK ที่ดาวน์โหลดต่ำกว่า PadFont ที่ติดตั้งอยู่ Android จึงปฏิเสธการติดตั้งแบบลดเวอร์ชัน กรุณาดาวน์โหลด APK ล่าสุดจากหน้ารีลีสอีกครั้ง"},
      {"update_downgrade_status", "내려받은 APK가 설치된 버전보다 낮아 설치할 수 없어요.", "The downloaded APK is older than the installed version, so it cannot be installed.", "下载的 APK 比已安装的版本旧，无法安装。", "ダウンロードした APK がインストール済みのバージョンより古いためインストールできません。", "Скачанный APK старше установленной версии, установка невозможна.", "APK ที่ดาวน์โหลดเก่ากว่าเวอร์ชันที่ติดตั้งอยู่ จึงติดตั้งไม่ได้"},
      {"update_package_mismatch_text", "내려받은 APK의 패키지 이름이 PadFont와 달라 설치할 수 없어요. 릴리스 페이지에서 PadFont의 정식 APK를 받아 주세요.", "The downloaded APK belongs to a different package, so it cannot be installed. Get the official PadFont APK from the release page.", "下载的 APK 属于其他软件包，无法安装。请从版本发布页获取 PadFont 的正式 APK。", "ダウンロードした APK のパッケージ名が PadFont と異なるためインストールできません。リリースページから PadFont の公式 APK を入手してください。", "Скачанный APK относится к другому пакету, поэтому его нельзя установить. Скачайте официальный APK PadFont со страницы релиза.", "APK ที่ดาวน์โหลดเป็นแพ็กเกจอื่น จึงติดตั้งไม่ได้ กรุณารับ APK ทางการของ PadFont จากหน้ารีลีส"},
      {"update_package_mismatch_status", "패키지 이름이 달라 이 앱 위에 설치할 수 없어요.", "Package name mismatch — this APK cannot be installed over PadFont.", "软件包名称不一致，无法覆盖安装此应用。", "パッケージ名が異なるため、このアプリの上にインストールできません。", "Имя пакета не совпадает — этот APK нельзя установить поверх PadFont.", "ชื่อแพ็กเกจไม่ตรงกัน จึงติดตั้งทับแอปนี้ไม่ได้"},
      {"update_cache_missing", "내려받은 업데이트 파일이 감지되지 않았어요. 다시 내려받아 주세요.", "The downloaded update file is missing. Please download it again.", "找不到已下载的更新文件。请重新下载。", "ダウンロードしたアップデートファイルが見つかりません。もう一度ダウンロードしてください。", "Скачанный файл обновления не найден. Скачайте его заново.", "ไม่พบไฟล์อัปเดตที่ดาวน์โหลดไว้ กรุณาดาวน์โหลดอีกครั้ง"},
      {"update_no_installer", "이 기기에서 APK 설치 화면을 열 수 있는 앱을 찾지 못했어요. 릴리스 페이지에서 APK를 직접 받아 주세요.", "No app on this device can open the APK installer screen. Please download the APK directly from the release page.", "此设备上找不到可打开 APK 安装界面的应用。请从版本发布页直接下载 APK。", "この端末には APK インストール画面を開けるアプリが見つかりませんでした。リリースページから APK を直接ダウンロードしてください。", "На этом устройстве не нашлось приложения, открывающего экран установки APK. Скачайте APK напрямую со страницы релиза.", "ไม่พบแอปในอุปกรณ์ที่เปิดหน้าติดตั้ง APK ได้ กรุณาดาวน์โหลด APK โดยตรงจากหน้ารีลีส"},
      {"update_failed", "업데이트 확인 실패: %1$s", "Update check failed: %1$s", "检查更新失败：%1$s", "アップデート確認に失敗: %1$s", "Не удалось проверить обновления: %1$s", "ตรวจสอบอัปเดตไม่สำเร็จ: %1$s"},
      {"update_dialog_title", "새 버전 v%1$s", "New version v%1$s", "新版本 v%1$s", "新バージョン v%1$s", "Новая версия v%1$s", "เวอร์ชันใหม่ v%1$s"},
      {"update_dialog_versions", "지금 v%1$s → 새 버전 v%2$s", "Now v%1$s → new version v%2$s", "当前 v%1$s → 新版本 v%2$s", "現在 v%1$s → 新バージョン v%2$s", "Сейчас v%1$s → новая версия v%2$s", "ตอนนี้ v%1$s → เวอร์ชันใหม่ v%2$s"},
      {"update_dialog_notes_title", "변경점", "What's new", "更新内容", "変更点", "Что нового", "สิ่งที่เปลี่ยนแปลง"},
      {"update_dialog_notes_empty", "변경점 정보가 없어요.", "No changelog details were provided.", "没有更新说明。", "変更点の情報がありません。", "Описание изменений отсутствует.", "ไม่มีรายละเอียดการเปลี่ยนแปลง"},
      {"update_now", "업데이트", "Update", "更新", "アップデート", "Обновить", "อัปเดต"},
      {"update_later", "나중에", "Later", "稍后", "後で", "Позже", "ภายหลัง"},
      {"update_downloading", "업데이트를 내려받는 중…", "Downloading the update…", "正在下载更新…", "アップデートをダウンロード中…", "Загрузка обновления…", "กำลังดาวน์โหลดอัปเดต…"},
      {"update_verifying", "SHA-256을 검증하는 중…", "Verifying SHA-256…", "正在校验 SHA-256…", "SHA-256 を検証中…", "Проверка SHA-256…", "กำลังตรวจสอบ SHA-256…"},
      {"update_download_failed", "업데이트 다운로드 실패: %1$s", "Update download failed: %1$s", "下载更新失败：%1$s", "アップデートのダウンロード失敗: %1$s", "Не удалось скачать обновление: %1$s", "ดาวน์โหลดอัปเดตไม่สำเร็จ: %1$s"},
      {"update_verify_failed", "SHA-256 검증에 실패해 받은 파일을 삭제했어요. 다시 시도해 주세요.", "SHA-256 verification failed, so the downloaded file was deleted. Please try again.", "SHA-256 校验失败，已删除下载的文件。请重试。", "SHA-256 の検証に失敗したため、ダウンロードしたファイルを削除しました。もう一度お試しください。", "Проверка SHA-256 не прошла, скачанный файл удалён. Повторите попытку.", "ตรวจสอบ SHA-256 ไม่ผ่าน จึงลบไฟล์ที่ดาวน์โหลดแล้ว กรุณาลองใหม่"},
      {"update_no_asset", "이 릴리스에는 설치할 APK나 SHA-256 정보가 없어요.", "This release has no APK or SHA-256 information to install.", "此版本没有可安装的 APK 或 SHA-256 信息。", "このリリースにはインストールできる APK や SHA-256 情報がありません。", "В этом релизе нет APK или данных SHA-256 для установки.", "รีลีสนี้ไม่มี APK หรือข้อมูล SHA-256 สำหรับติดตั้ง"},
      {"update_need_install_permission", "설치 권한이 필요해요. 열린 설정 화면에서 PadFont의 '알 수 없는 앱 설치'를 허용한 뒤 다시 돌아와 주세요.", "Install permission is needed. Allow 'Install unknown apps' for PadFont on the screen that opened, then come back.", "需要安装权限。请在打开的设置中允许 PadFont“安装未知应用”，然后返回。", "インストール権限が必要です。開いた設定画面で PadFont の「提供元不明のアプリをインストール」を許可してから戻ってください。", "Нужно разрешение на установку. Разрешите PadFont «Установка неизвестных приложений» в открывшихся настройках и вернитесь.", "ต้องมีสิทธิ์ติดตั้ง กรุณาอนุญาต 'ติดตั้งแอปที่ไม่รู้จัก' ให้ PadFont ในหน้าตั้งค่าที่เปิดขึ้น แล้วกลับมา"},
      {"update_install_ready", "다운로드와 검증을 마쳤어요. 설치 화면에서 업데이트를 눌러 주세요.", "Download and verification finished. Tap Update on the install screen.", "下载和校验已完成。请在安装界面点按更新。", "ダウンロードと検証が完了しました。インストール画面でアップデートを押してください。", "Загрузка и проверка завершены. Нажмите «Обновить» на экране установки.", "ดาวน์โหลดและตรวจสอบเสร็จแล้ว แตะอัปเดตในหน้าติดตั้ง"},
      {"update_install_open_failed", "설치 화면을 열지 못했어요: %1$s", "Could not open the install screen: %1$s", "无法打开安装界面：%1$s", "インストール画面を開けませんでした: %1$s", "Не удалось открыть экран установки: %1$s", "เปิดหน้าติดตั้งไม่ได้: %1$s"},
      {"update_auto_off", "자동 확인이 꺼져 있어요.", "Automatic checking is off.", "自动检查已关闭。", "自動確認はオフです。", "Автопроверка отключена.", "ปิดการตรวจสอบอัตโนมัติอยู่"},
      {"guide_verified_title", "실기기 검증 완료", "Verified on a real device", "真机验证完成", "実機で検証済み", "Проверено на реальном устройстве", "ตรวจสอบบนอุปกรณ์จริงแล้ว"},
      {"guide_verified_text", "OPD2515 · ColorOS 17에서 폰트 적용 + 소프트 리부팅으로 시스템 전체에 폰트가 적용되는 것을 확인했어요. 이 설명서는 그 검증을 마친 v1.0.0 기준이에요.", "Confirmed on an OPD2515 · ColorOS 17: applying a font and soft rebooting changes the system font everywhere. This guide is based on v1.0.0, which passed that check.", "已在 OPD2515 · ColorOS 17 上确认：应用字体并软重启后系统字体全部生效。本指南基于通过验证的 v1.0.0。", "OPD2515 · ColorOS 17 でフォント適用＋ソフトリブートによりシステム全体にフォントが反映されることを確認しました。このガイドは検証済みの v1.0.0 が基準です。", "Подтверждено на OPD2515 · ColorOS 17: после применения шрифта и мягкой перезагрузки шрифт меняется во всей системе. Это руководство для проверенной версии v1.0.0.", "ยืนยันบน OPD2515 · ColorOS 17 แล้วว่าการใช้ฟอนต์และการรีบูตแบบซอฟต์ทำให้ฟอนต์เปลี่ยนทั่วทั้งระบบ คู่มือนี้ใช้กับ v1.0.0 ที่ผ่านการตรวจสอบแล้ว"},
      {"compare_title", "내 문장 비교", "Compare my sentence", "比较我的句子", "自分の文章で比較", "Сравнить своё предложение", "เปรียบเทียบประโยคของฉัน"},
      {"compare_desc", "한 줄을 입력하면 지금 시스템 글꼴과 선택한 폰트를 같은 크기(18sp)로 나란히 보여 줘요.", "Type one line: the current system typeface and the picked font are shown side by side at the same size (18 sp).", "输入一行文字，即可按相同字号（18sp）并排查看当前系统字体与所选字体。", "1 行入力すると、現在のシステムフォントと選択したフォントを同じサイズ（18sp）で並べて表示します。", "Введите одну строку — текущий системный шрифт и выбранный шрифт показываются рядом одним размером (18 sp).", "พิมพ์หนึ่งบรรทัด ระบบจะแสดงฟอนต์ระบบปัจจุบันกับฟอนต์ที่เลือกเคียงกันด้วยขนาดเดียวกัน (18sp)"},
      {"compare_hint", "한 줄 문장을 입력하세요 (예: 밝은 한글 ₩9,800 23℃ ← →)", "Type a one-line sentence (e.g. 밝은 한글 ₩9,800 23℃ ← →)", "输入一行句子（例：밝은 한글 ₩9,800 23℃ ← →）", "1 行の文章を入力（例: 밝은 한글 ₩9,800 23℃ ← →）", "Введите одну строку (например, 밝은 한글 ₩9,800 23℃ ← →)", "พิมพ์ประโยคหนึ่งบรรทัด (เช่น 밝은 한글 ₩9,800 23℃ ← →)"},
      {"compare_input_desc", "비교할 문장 입력", "Sentence to compare", "输入要比较的句子", "比較する文章を入力", "Введите предложение для сравнения", "ป้อนประโยคที่จะเปรียบเทียบ"},
      {"compare_default_label", "기본 글꼴 (현재 시스템)", "Default (current system)", "默认字体（当前系统）", "基本フォント（現在のシステム）", "Основной (текущая система)", "ฟอนต์เริ่มต้น (ระบบปัจจุบัน)"},
      {"compare_candidate_label", "%1$s (선택한 폰트)", "%1$s (picked font)", "%1$s（所选字体）", "%1$s（選択したフォント）", "%1$s (выбранный шрифт)", "%1$s (ฟอนต์ที่เลือก)"},
      {"compare_fallback_title", "일부 글자는 대체 글꼴로 보여요", "Some characters come from a fallback font", "部分字符由替代字体显示", "一部の文字は代替フォントで表示されます", "Часть символов показана резервным шрифтом", "อักขระบางตัวแสดงด้วยฟอนต์สำรอง"},
      {"compare_fallback_text", "%1$s — 이 글자는 선택한 폰트의 문자표(cmap)에 없어 기기의 기본 글꼴로 그려집니다. 미리보기 모양을 선택한 폰트의 글자로 단정하지 마세요.", "%1$s — these characters are not in the picked font's character map (cmap), so the device draws them with its default font. Do not assume this preview shows the picked font's own glyphs.", "%1$s — 这些字符不在所选字体的字符表（cmap）中，因此由设备默认字体绘制。请勿把预览中的字形当作所选字体的字形。", "%1$s — これらの文字は選択したフォントの文字マップ（cmap）にないため、端末の既定フォントで描画されます。プレビューの形を選択したフォントの字形と決めつけないでください。", "%1$s — этих символов нет в таблице символов (cmap) выбранного шрифта, поэтому устройство рисует их стандартным шрифтом. Не считайте показанную форму глифом выбранного шрифта.", "%1$s — อักขระเหล่านี้ไม่อยู่ในตารางอักขระ (cmap) ของฟอนต์ที่เลือก อุปกรณ์จึงวาดด้วยฟอนต์เริ่มต้น อย่าถือว่ารูปที่เห็นในตัวอย่างคือ glyph ของฟอนต์ที่เลือก"},
      {"compare_fallback_note", "위 글자는 기본 글꼴로 대신 그려져 선택한 폰트의 모양과 다를 수 있어요.", "Those characters are drawn by a fallback font and may not look like the picked font.", "上述字符由替代字体绘制，可能与所选字体的外观不同。", "上の文字は代替フォントで描かれるため、選択したフォントの見た目と違う場合があります。", "Эти символы рисует резервный шрифт, поэтому они могут выглядеть не так, как выбранный шрифт.", "อักขระด้านบนถูกวาดด้วยฟอนต์สำรอง จึงอาจไม่เหมือนหน้าตาของฟอนต์ที่เลือก"},
      {"compare_all_supported", "문자표 확인: 이 문장의 모든 글자가 선택한 폰트에 들어 있어요(공백·제어 문자 제외).", "Character map: every character of this sentence is in the picked font (spaces and control characters excluded).", "字符表检查：该句子的所有字符都包含在所选字体中（空格和控制字符除外）。", "文字マップ確認: この文章のすべての文字が選択したフォントに含まれています（空白・制御文字を除く）。", "Таблица символов: все символы этого предложения есть в выбранном шрифте (кроме пробелов и управляющих символов).", "ตรวจตารางอักขระ: อักขระทุกตัวในประโยคนี้มีอยู่ในฟอนต์ที่เลือก (ไม่รวมช่องว่างและอักขระควบคุม)"},
      {"compare_coverage_unknown", "문자표를 읽지 못해 어떤 글자가 대체 글꼴로 그려지는지는 확인하지 못했어요.", "The character map could not be read, so which characters use a fallback font is unknown.", "无法读取字符表，因此无法确认哪些字符会使用替代字体。", "文字マップを読み取れなかったため、どの文字が代替フォントになるかは確認できません。", "Таблицу символов прочитать не удалось, поэтому неизвестно, какие символы используют резервный шрифт.", "อ่านตารางอักขระไม่ได้ จึงไม่ทราบว่าอักขระใดใช้ฟอนต์สำรอง"},
      {"compare_read_failed_note", "폰트 파일을 읽지 못해 두 쪽 모두 기본 글꼴로 보여요.", "The font file could not be read, so both sides show the default font.", "无法读取字体文件，两侧都显示默认字体。", "フォントファイルを読み取れないため、両側とも既定フォントで表示しています。", "Файл шрифта не прочитан, поэтому обе стороны показаны стандартным шрифтом.", "อ่านไฟล์ฟอนต์ไม่ได้ ทั้งสองฝั่งจึงแสดงฟอนต์เริ่มต้น"},
      {"compare_privacy_note", "입력한 문장은 저장하지 않아요 · 현재 적용 중인 폰트가 있으면 '기본 글꼴'은 그 글꼴이에요.", "Your sentence is not saved · if a font is currently applied, \"Default\" is that applied font.", "输入的句子不会保存 · 若当前已应用字体，“默认字体”就是该字体。", "入力した文章は保存しません · 現在フォントを適用中なら「基本フォント」はそのフォントです。", "Введённое предложение не сохраняется · если шрифт сейчас применён, «Основной» — это он.", "ประโยคที่พิมพ์จะไม่ถูกบันทึก · หากกำลังใช้ฟอนต์อยู่ ฟอนต์เริ่มต้นคือฟอนต์ที่ใช้อยู่"},
      {"compare_chip_batchim", "받침", "Batchim", "收音", "パッチム", "Патчим", "ตัวสะกด"},
      {"compare_chip_symbols", "기호 ₩ ℃", "Symbols ₩ ℃", "符号 ₩ ℃", "記号 ₩ ℃", "Символы ₩ ℃", "สัญลักษณ์ ₩ ℃"},
      {"compare_chip_arrows", "화살표 ← →", "Arrows ← →", "箭头 ← →", "矢印 ← →", "Стрелки ← →", "ลูกศร ← →"},
      {"compare_chip_digits", "숫자 0-9", "Digits 0-9", "数字 0-9", "数字 0-9", "Цифры 0-9", "ตัวเลข 0-9"},
      {"compare_chip_mixed", "혼합 문자", "Mixed", "混合字符", "混在文字", "Смешанные", "อักขระผสม"},
      {"compare_chip_reset", "기본 예시", "Default", "默认示例", "既定の例", "Пример по умолчанию", "ตัวอย่างเริ่มต้น"},
      {"compare_chip_desc", "%1$s 예시 문장 넣기", "Fill with the %1$s example", "填入“%1$s”示例", "%1$s の例文を入力", "Вставить пример «%1$s»", "ใส่ประโยคตัวอย่าง %1$s"},
      {"scope_latin_bleed_title", "한글이 함께 바뀔 수 있어요", "Korean may change too", "韩文也可能一起改变", "韓国語も一緒に変わる可能性があります", "Корейский текст тоже может измениться", "ภาษาเกาหลีอาจเปลี่ยนไปด้วย"},
      {"scope_latin_bleed_text", "이 폰트에는 한글 글리프도 들어 있어요. ColorOS 17은 sans-serif 계열을 한글 글꼴보다 먼저 보기 때문에, '영문만' 범위여도 한글이 선택한 폰트로 그려질 수 있어요. 한글을 순정으로 유지하려면 한글 글리프가 없는 폰트를 고르세요.", "This font also carries Hangul glyphs. ColorOS 17 reads the sans-serif family before the Korean family, so Korean text can be drawn with the picked font even in \"English only\" scope. To keep stock Korean, choose a font without Hangul glyphs.", "此字体也包含韩文字形。ColorOS 17 会先读取 sans-serif 字族再读取韩文字族，因此即使选择“仅英文”范围，韩文也可能用所选字体显示。若想保留原厂韩文，请选择不含韩文字形的字体。", "このフォントには韓国語のグリフも含まれています。ColorOS 17 は韓国語フォントより先に sans-serif ファミリーを読むため、「英語のみ」の範囲でも韓国語が選択したフォントで描画されることがあります。韓国語を純正のままにするには、韓国語グリフのないフォントを選んでください。", "В этом шрифте есть и корейские глифы. ColorOS 17 читает семейство sans-serif раньше корейского семейства, поэтому корейский текст может рисоваться выбранным шрифтом даже в режиме «Только английский». Чтобы оставить стандартный корейский, выберите шрифт без корейских глифов.", "ฟอนต์นี้มี glyph ภาษาเกาหลีอยู่ด้วย ColorOS 17 อ่านตระกูล sans-serif ก่อนตระกูลภาษาเกาหลี ข้อความเกาหลีจึงอาจถูกวาดด้วยฟอนต์ที่เลือกแม้อยู่ในขอบเขต \"อังกฤษเท่านั้น\" หากต้องการคงภาษาเกาหลีเดิม ให้เลือกฟอนต์ที่ไม่มี glyph ภาษาเกาหลี"},
      {"recovery_title", "복구 상태", "Recovery status", "恢复状态", "復元状態", "Состояние восстановления", "สถานะการคืนค่า"},
      {"recovery_summary", "적용 전 백업과 적용 후 복구 확인, 재부팅 뒤 자동 재적용(부팅 훅) 상태를 지금 상태 검사 결과로 보여 줘요. [다시 확인]이나 화면으로 돌아올 때 다시 읽어요.", "Shows the pre-apply backup, the post-apply verify state and the automatic re-apply after reboot (boot hook) from the current status check. Re-read with [Check again] or when the screen returns.", "根据当前状态检查结果显示应用前备份、应用后恢复确认以及重启后自动重新应用（启动钩子）状态。点按[重新检查]或返回此界面时会重新读取。", "適用前のバックアップ、適用後の復元確認、再起動後の自動再適用（ブートフック）の状態を現在の状態チェック結果で示します。[再確認]や画面に戻ったときに読み直します。", "Показывает резервную копию до применения, проверку восстановления после применения и автоповтор после перезагрузки (загрузочный хук) по текущим результатам проверки. Перечитывается кнопкой [Проверить снова] или при возврате на экран.", "แสดงข้อมูลสำรองก่อนใช้งาน สถานะตรวจสอบการคืนค่าหลังใช้งาน และการนำกลับใช้อัตโนมัติหลังรีบูต (ฮุกบูต) จากผลตรวจสถานะปัจจุบัน จะอ่านใหม่เมื่อแตะ [ตรวจสอบอีกครั้ง] หรือกลับเข้าหน้าจอ"},
      {"recovery_backup_label", "적용 전 백업", "Pre-apply backup", "应用前备份", "適用前バックアップ", "Копия до применения", "ข้อมูลสำรองก่อนใช้งาน"},
      {"recovery_restore_label", "적용 후 복구 확인", "Post-apply verify", "应用后恢复确认", "適用後の復元確認", "Проверка после применения", "ตรวจสอบการคืนค่าหลังใช้งาน"},
      {"recovery_hook_label", "재부팅 후 재적용", "Re-apply after reboot", "重启后重新应用", "再起動後の再適用", "Повтор после перезагрузки", "นำกลับใช้หลังรีบูต"},
      {"pill_backup_present", "저장됨", "Saved", "已保存", "保存済み", "Сохранено", "บันทึกแล้ว"},
      {"pill_backup_none", "없음", "None", "无", "なし", "Нет", "ไม่มี"},
      {"pill_restore_ok", "적용 확인", "Verified", "已确认应用", "適用確認済み", "Подтверждено", "ยืนยันการใช้งานแล้ว"},
      {"pill_restore_unverified", "확인 필요", "Needs check", "需要确认", "要確認", "Нужна проверка", "ต้องตรวจสอบ"},
      {"pill_restore_error", "복구 오류", "Restore error", "恢复错误", "復元エラー", "Ошибка восстановления", "ข้อผิดพลาดการคืนค่า"},
      {"pill_restore_off", "순정 복구됨", "Stock restored", "已恢复原厂", "純正に復元済み", "Стандарт восстановлен", "คืนค่าเดิมแล้ว"},
      {"pill_hook_on", "훅 있음", "Hook on", "钩子已启用", "フックあり", "Хук есть", "มีฮุก"},
      {"pill_hook_orphan", "정리 필요", "Cleanup needed", "需要清理", "整理が必要", "Нужна очистка", "ต้องล้างค่า"},
      {"pill_hook_missing", "훅 없음", "No hook", "无钩子", "フックなし", "Нет хука", "ไม่มีฮุก"},
      {"pill_hook_none", "없음", "None", "无", "なし", "Нет", "ไม่มี"},
      {"detail_backup_present", "%1$s 사본과 마운트 목록이 /data/adb/padfont에 저장돼 있어요. 순정 시스템 파일은 수정하지 않습니다.", "A copy of %1$s and its mount list are saved in /data/adb/padfont. Stock system files are never modified.", "已在 /data/adb/padfont 保存 %1$s 副本和挂载列表。不会修改原厂系统文件。", "%1$s のコピーとマウント一覧が /data/adb/padfont に保存されています。純正のシステムファイルは変更しません。", "Копия %1$s и список монтирования сохранены в /data/adb/padfont. Системные файлы не изменяются.", "สำเนา %1$s และรายการเมานต์บันทึกไว้ใน /data/adb/padfont ไม่มีการแก้ไขไฟล์ระบบเดิม"},
      {"detail_backup_none", "아직 저장된 폰트 사본이 없어요. PadFont는 순정 파일을 수정하지 않아 백업 없이도 완전 재부팅으로 순정 복구됩니다.", "No saved font copy yet. PadFont never modifies stock files, so a full reboot restores stock without a backup.", "尚未保存字体副本。PadFont 不会修改原厂文件，因此无需备份，完整重启即可恢复原厂。", "保存されたフォントのコピーはまだありません。PadFont は純正ファイルを変更しないため、バックアップなしでも完全再起動で純正に戻ります。", "Сохранённой копии шрифта пока нет. PadFont не изменяет системные файлы, поэтому полная перезагрузка возвращает стандарт и без копии.", "ยังไม่มีสำเนาฟอนต์ที่บันทึกไว้ PadFont ไม่แก้ไขไฟล์เดิม รีบูตเต็มรูปแบบจึงคืนค่าเดิมได้โดยไม่ต้องสำรอง"},
      {"detail_restore_active", "지금 마운트 %1$d개가 활성이고 마지막 적용 기록도 active %1$d로 일치해요. 완전 재부팅하면 항상 순정으로 돌아갑니다.", "%1$d mounts are active now and the last apply record matches them (active %1$d). A full reboot always returns to stock.", "当前有 %1$d 个挂载处于活动状态，且与上次应用记录一致（active %1$d）。完整重启后始终恢复原厂。", "現在 %1$d 個のマウントが有効で、最後の適用記録とも一致しています（active %1$d）。完全再起動すれば常に純正に戻ります。", "Сейчас активно %1$d монтирований, и последняя запись применения совпадает с ними (active %1$d). Полная перезагрузка всегда возвращает стандарт.", "ตอนนี้มีการเมานต์ทำงาน %1$d รายการ และบันทึกการใช้งานล่าสุดตรงกัน (active %1$d) รีบูตเต็มรูปแบบจะกลับเป็นค่าเดิมเสมอ"},
      {"detail_restore_mismatch", "마운트는 %1$d개 활성이지만 마지막 적용 기록과 달라요. [다시 확인]을 눌러 실제 상태를 다시 읽어 보세요.", "%1$d mounts are active, but the last apply record does not match. Tap [Check again] to re-read the real state.", "%1$d 个挂载处于活动状态，但与上次应用记录不一致。请点按[重新检查]重新读取实际状态。", "%1$d 個のマウントが有効ですが、最後の適用記録と一致しません。[再確認]を押して実際の状態を読み直してください。", "Активно %1$d монтирований, но последняя запись применения не совпадает. Нажмите [Проверить снова], чтобы перечитать состояние.", "มีการเมานต์ทำงาน %1$d รายการ แต่ไม่ตรงกับบันทึกการใช้งานล่าสุด แตะ [ตรวจสอบอีกครั้ง] เพื่ออ่านสถานะจริงใหม่"},
      {"detail_restore_error", "마지막 font.sh 기록: error: %1$s", "Last font.sh record: error: %1$s", "上次 font.sh 记录：error: %1$s", "最後の font.sh 記録: error: %1$s", "Последняя запись font.sh: error: %1$s", "บันทึก font.sh ล่าสุด: error: %1$s"},
      {"detail_restore_off", "마운트가 없고 마지막 복구 기록도 off예요. 순정(기본) 글꼴 상태입니다.", "No mounts are active and the last restore record is off. The device is on the stock (default) font.", "没有活动挂载，上次恢复记录为 off。当前为原厂（默认）字体状态。", "マウントはなく、最後の復元記録も off です。純正（既定）フォントの状態です。", "Монтирований нет, и последняя запись восстановления — off. Используется стандартный (основной) шрифт.", "ไม่มีการเมานต์ และบันทึกการคืนค่าล่าสุดเป็น off ขณะนี้เป็นฟอนต์เดิม (ค่าเริ่มต้น)"},
      {"detail_restore_unknown", "아직 적용·복구 기록이 없어요. 폰트를 적용한 뒤 이 항목이 실제 마운트와 기록을 대조합니다.", "No apply or restore record yet. After you apply a font, this row compares the live mounts with the record.", "尚无应用或恢复记录。应用字体后，此项会对照实际挂载与记录。", "適用・復元の記録はまだありません。フォントを適用すると、この項目が実際のマウントと記録を照合します。", "Записей применения или восстановления пока нет. После применения шрифта строка сравнит реальные монтирования с записью.", "ยังไม่มีบันทึกการใช้งานหรือคืนค่า หลังใช้ฟอนต์แล้วรายการนี้จะเทียบการเมานต์จริงกับบันทึก"},
      {"detail_hook_present", "/data/adb/post-fs-data.d/padfont.sh 부팅 훅이 있어, 루팅이 살아 있는 재부팅 뒤 저장된 폰트를 자동으로 다시 적용해요.", "The boot hook /data/adb/post-fs-data.d/padfont.sh exists, so a reboot with root active re-applies the saved font automatically.", "存在启动钩子 /data/adb/post-fs-data.d/padfont.sh，因此 root 仍有效的重启后会自动重新应用已保存字体。", "ブートフック /data/adb/post-fs-data.d/padfont.sh があるため、root が有効な再起動後に保存済みフォントを自動で再適用します。", "Есть загрузочный хук /data/adb/post-fs-data.d/padfont.sh: после перезагрузки с активным root сохранённый шрифт применится автоматически.", "มีฮุกบูต /data/adb/post-fs-data.d/padfont.sh ดังนั้นหลังรีบูตที่ยังมีรูท ระบบจะนำฟอนต์ที่บันทึกไว้กลับมาใช้ให้อัตโนมัติ"},
      {"detail_hook_orphan", "부팅 훅만 남아 있어요. 저장된 폰트가 없으면 아무 일도 하지 않지만 [순정 복구]로 정리할 수 있어요.", "Only the boot hook is left. Without a saved font it does nothing, and [Restore stock] cleans it up.", "只剩启动钩子。没有已保存字体会什么都不做，可用[恢复原厂]清理。", "ブートフックだけが残っています。保存済みフォントがなければ何もせず、[純正に復元]で整理できます。", "Остался только загрузочный хук. Без сохранённого шрифта он ничего не делает; [Восстановить стандартный] его уберёт.", "เหลือเพียงฮุกบูต หากไม่มีฟอนต์ที่บันทึกไว้ก็จะไม่ทำอะไร และ [คืนค่าเป็นแบบเดิม] ล้างออกได้"},
      {"detail_hook_missing", "저장된 폰트는 있지만 부팅 훅이 없어요. [저장된 폰트 재적용]을 누르면 훅이 다시 설치됩니다.", "A saved font exists but the boot hook is missing. Tap [Reapply saved font] to install the hook again.", "已有保存的字体，但缺少启动钩子。点按[重新应用已保存字体]会重新安装钩子。", "保存済みフォントはありますがブートフックがありません。[保存済みフォントを再適用]を押すとフックが再インストールされます。", "Сохранённый шрифт есть, но загрузочного хука нет. Нажмите [Применить сохранённый шрифт снова], чтобы установить хук.", "มีฟอนต์ที่บันทึกไว้แต่ไม่มีฮุกบูต แตะ [ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง] เพื่อติดตั้งฮุกใหม่"},
      {"detail_hook_none", "순정 상태이며 부팅 훅이 없습니다. 완전 재부팅하면 항상 순정 글꼴로 돌아갑니다.", "Stock state with no boot hook. A full reboot always returns the stock font.", "原厂状态，没有启动钩子。完整重启后始终恢复原厂字体。", "純正状態でブートフックはありません。完全再起動すれば常に純正フォントに戻ります。", "Стандартное состояние без загрузочного хука. Полная перезагрузка всегда возвращает стандартный шрифт.", "เป็น状態เดิมและไม่มีฮุกบูต รีบูตเต็มรูปแบบจะกลับเป็นฟอนต์เดิมเสมอ"},
  };

  private static final Map<String, String[]> ROWS_BY_KEY;
  private static final Map<String, Map<String, String>> BY_LANG;
  private static final String[] ALL_KEYS;

  static {
    Map<String, String[]> byKey = new LinkedHashMap<>();
    Map<String, Map<String, String>> byLang = new LinkedHashMap<>();
    for (String code : CODES) byLang.put(code, new LinkedHashMap<String, String>());
    List<String> keys = new ArrayList<>();
    for (String[] row : ROWS) {
      String key = row[0];
      byKey.put(key, row);
      keys.add(key);
      for (int i = 0; i < CODES.length; i++) byLang.get(CODES[i]).put(key, row[i + 1]);
    }
    ROWS_BY_KEY = Collections.unmodifiableMap(byKey);
    Map<String, Map<String, String>> frozen = new LinkedHashMap<>();
    for (String code : CODES) frozen.put(code, Collections.unmodifiableMap(byLang.get(code)));
    BY_LANG = Collections.unmodifiableMap(frozen);
    ALL_KEYS = keys.toArray(new String[0]);
  }

  // ---------------------------------------------------------------- language selection

  public static String current() {
    return active;
  }

  /** Sets the active UI language; an unknown code falls back to English. */
  public static void setActive(String code) {
    String c = normalize(code);
    active = c == null ? FALLBACK : c;
  }

  /**
   * Normalizes a language code or locale tag to one of the six supported codes, or null when the
   * value is not one of them. {@code zh-CN}, {@code zh-TW}, {@code zh-Hans} etc. all map to
   * {@code zh}.
   */
  public static String normalize(String value) {
    if (value == null) return null;
    String t = value.trim().toLowerCase(Locale.ROOT).replace('_', '-');
    if (t.isEmpty()) return null;
    int sep = t.indexOf('-');
    String base = sep < 0 ? t : t.substring(0, sep);
    if ("ko".equals(base)) return KO;
    if ("en".equals(base)) return EN;
    if ("zh".equals(base)) return ZH;
    if ("ja".equals(base)) return JA;
    if ("ru".equals(base)) return RU;
    if ("th".equals(base)) return TH;
    return null;
  }

  /**
   * Maps a device locale tag to a supported language. Any locale outside the six supported ones
   * (including null or empty) always falls back to English.
   */
  public static String matchLocale(String deviceLocale) {
    String c = normalize(deviceLocale);
    return c == null ? FALLBACK : c;
  }

  /**
   * Resolves the UI language: a valid manual stored selection wins; missing, blank, {@code system}
   * or unknown values follow the device locale (which itself falls back to English).
   */
  public static String resolve(String storedPreference, String deviceLocale) {
    String manual = normalize(storedPreference);
    if (manual != null) return manual;
    return matchLocale(deviceLocale);
  }

  /** Picker value read from a store: one of the six codes, or {@link #AUTO}. */
  public static String selectedValue(Store store) {
    String raw = store == null ? null : store.read(KEY, AUTO);
    if (raw == null) return AUTO;
    String t = raw.trim();
    if (t.isEmpty() || AUTO.equalsIgnoreCase(t)) return AUTO;
    String code = normalize(t);
    return code == null ? AUTO : code;
  }

  /** Manual picker value wins; only {@code AUTO} (missing/blank/system/unknown) uses the device. */
  public static String resolveFrom(Store store, String deviceLocale) {
    if (store == null) return matchLocale(deviceLocale);
    String stored = selectedValue(store);
    if (AUTO.equals(stored)) return matchLocale(deviceLocale);
    return stored;
  }

  /** Stores a picker value: one of the six codes, or {@code system} for auto. */
  public static void saveSelection(Store store, String value) {
    if (store == null) return;
    String v = value == null ? "" : value.trim();
    if (AUTO.equalsIgnoreCase(v)) {
      store.write(KEY, AUTO);
      return;
    }
    String code = normalize(v);
    store.write(KEY, code == null ? AUTO : code);
  }

  /** The language name shown in the picker, in its own language; null for unknown codes. */
  public static String nativeName(String code) {
    String c = normalize(code);
    if (c == null) return null;
    for (int i = 0; i < CODES.length; i++) {
      if (CODES[i].equals(c)) return NATIVE_NAMES[i];
    }
    return null;
  }

  // ---------------------------------------------------------------- lookup

  /** Translated string in the active language. Unknown keys return the key itself. */
  public static String t(String key) {
    return t(active, key);
  }

  /** Translated string for an explicit language code (falls back to English, then the key). */
  public static String t(String lang, String key) {
    String c = normalize(lang);
    Map<String, String> m = BY_LANG.get(c == null ? FALLBACK : c);
    String v = m == null ? null : m.get(key);
    if (v == null) {
      Map<String, String> en = BY_LANG.get(FALLBACK);
      v = en == null ? null : en.get(key);
    }
    return v == null ? key : v;
  }

  /** Formats a translated pattern (indexed placeholders like {@code %1$s}) in the active language. */
  public static String f(String key, Object... args) {
    return format(active, key, args);
  }

  /** Formats a translated pattern for an explicit language. Never throws on bad placeholders. */
  public static String format(String lang, String key, Object... args) {
    String pattern = t(lang, key);
    if (args == null || args.length == 0) return pattern;
    try {
      return String.format(Locale.ROOT, pattern, args);
    } catch (RuntimeException e) {
      return pattern;
    }
  }

  /** Raw table value for a language (null when the key or language is unknown). Test helper. */
  public static String raw(String lang, String key) {
    String c = normalize(lang);
    Map<String, String> m = BY_LANG.get(c == null ? FALLBACK : c);
    return m == null ? null : m.get(key);
  }

  public static boolean hasKey(String key) {
    return key != null && ROWS_BY_KEY.containsKey(key);
  }

  public static int keyCount() {
    return ALL_KEYS.length;
  }

  public static String[] allKeys() {
    return ALL_KEYS.clone();
  }
}
