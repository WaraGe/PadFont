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
      {"app_tagline", "임시 루팅(su)으로 시스템 폰트만 바꿔요. 훅 없음 · 권한 0개.", "Change only the system font with temporary root (su). No hooks · zero permissions.", "仅通过临时 root(su)更换系统字体。无钩子 · 零权限。", "一時 root(su) だけでシステムフォントを変更します。フックなし · 権限 0 個。", "Меняет только системный шрифт через временный root (su). Без хуков · ноль разрешений.", "เปลี่ยนเฉพาะฟอนต์ระบบด้วยรูทชั่วคราว (su) ไม่มีฮุก · ไม่มีสิทธิ์เลย"},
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
      {"icon_summary", "런처에 표시할 아이콘을 골라요. 누르면 바로 바뀝니다.", "Pick the icon shown in the launcher. Tap one to switch right away.", "选择要显示在启动器中的图标。点按后立即更换。", "ランチャーに表示するアイコンを選びます。タップするとすぐに切り替わります。", "Выберите значок для лаунчера. Нажатие сразу переключает его.", "เลือกไอคอนที่จะแสดงในตัวเรียกแอป แตะแล้วเปลี่ยนทันที"},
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
      {"guide_title", "Shark-en 임시 루팅 3단계", "Shark-en temporary root in 3 steps", "Shark-en 临时 root 三步", "Shark-en 一時 root の3ステップ", "Временный root через Shark-en за 3 шага", "รูทชั่วคราวด้วย Shark-en ใน 3 ขั้นตอน"},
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
      {"summary_need_root", "임시 루팅(su)이 필요해요 · Shark-en + KernelSU", "Temporary root (su) needed · Shark-en + KernelSU", "需要临时 root(su) · Shark-en + KernelSU", "一時 root(su) が必要 · Shark-en + KernelSU", "Нужен временный root (su) · Shark-en + KernelSU", "ต้องมีรูทชั่วคราว (su) · Shark-en + KernelSU"},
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
      {"repo_commit_cleanup_failed", "폰트는 적용됐지만 저장 파일 정리 실패: %1$s\n소프트 리부팅 전에 [순정 복구]나 [저장된 폰트 재적용]이 동작하지 않을 수 있어요.", "The font was applied, but cleaning up saved files failed: %1$s\n[Restore stock] or [Reapply saved font] may not work before a soft reboot.", "字体已应用，但清理保存文件失败：%1$s\n软重启前 [恢复原厂字体] 或 [重新应用已保存字体] 可能无法使用。", "フォントは適用されましたが、保存ファイルの整理に失敗しました: %1$s\nソフトリブート前に [純正に復元] や [保存済みフォントを再適用] が動作しない可能性があります。", "Шрифт применён, но не удалось очистить сохранённые файлы: %1$s\nДо мягкой перезагрузки [Восстановить стандартный] или [Применить сохранённый шрифт снова] могут не работать.", "ใช้ฟอนต์แล้วแต่ล้างไฟล์ที่บันทึกไว้ล้มเหลว: %1$s\nก่อนรีบูตแบบซอฟต์ [คืนค่าเป็นแบบเดิม] หรือ [ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง] อาจใช้งานไม่ได้"},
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
      {"cmd_timeout", "명령이 응답하지 않아 시간 초과로 중단했어요.", "The command did not respond and was stopped after a timeout.", "命令无响应，已超时中止。", "コマンドが応答しないためタイムアウトで中断しました。", "Команда не отвечает, выполнение прервано по тайм-ауту.", "คำสั่งไม่ตอบสนอง จึงหยุดเพราะหมดเวลา"}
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
