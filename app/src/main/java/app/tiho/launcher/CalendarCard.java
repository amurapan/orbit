package app.tiho.launcher;

import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.*;
import java.time.temporal.TemporalAdjusters;

/** Local calendar, no access to events. A day opens the user's calendar at that date. */
final class CalendarCard {
  private final MainActivity a;
  private final Design d;
  private final LinearLayout box;
  private LocalDate cursor = LocalDate.now();
  private boolean expanded;

  CalendarCard(MainActivity a, boolean expanded) {
    this.a = a;
    d = a.d;
    this.expanded = expanded;
    box = d.column();
  }

  View build() {
    FrameLayout frame = new FrameLayout(a);
    frame.setBackground(d.shape(0xff142035, 24));
    frame.setClipToOutline(true);
    View scene = new View(a);
    scene.setBackground(new Backdrop(a, d.scene, false, false));
    frame.addView(scene);
    GradientDrawable gradient =
        new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT, new int[] {0xcf0b1424, 0xa409111c});
    box.setBackground(gradient);
    box.setPadding(d.dp(8), d.dp(12), d.dp(8), d.dp(14));
    frame.addView(box);
    refresh();
    return frame;
  }

  private void step(int n) {
    cursor = expanded ? cursor.plusMonths(n) : cursor.plusWeeks(n);
    refresh();
  }

  private void refresh() {
    box.removeAllViews();
    LocalDate today = LocalDate.now();
    LinearLayout head = d.row();
    String text = cursor.format(DateTimeFormatter.ofPattern("LLLL yyyy", a.locale()));
    text = text.substring(0, 1).toUpperCase(a.locale()) + text.substring(1);
    LinearLayout title = d.row();
    title.setPadding(d.dp(10), 0, 0, 0);
    title.setMinimumHeight(d.dp(48));
    TextView month = d.strong(text, 18, Design.IVORY);
    month.setMaxLines(2);
    month.setEllipsize(android.text.TextUtils.TruncateAt.END);
    month.setMaxWidth(d.dp(Math.max(92, a.contentWidthDp() - 187)));
    month.setPadding(0, 0, d.dp(7), 0);
    title.addView(month);
    title.addView(d.icon(expanded ? "up" : "down", Design.IVORY), d.sized(19, 19));
    d.tappable(
        title,
        text
            + (expanded
                ? a.t(", показать неделю", ", show week")
                : a.t(", показать месяц", ", show month")),
        () -> {
          expanded = !expanded;
          refresh();
        });
    head.addView(title, d.flex());
    for (int n : new int[] {-1, 1}) {
      ImageView arrow =
          d.iconButton(
              n < 0 ? "back" : "chevron",
              expanded
                  ? (n < 0
                      ? a.t("Предыдущий месяц", "Previous month")
                      : a.t("Следующий месяц", "Next month"))
                  : (n < 0
                      ? a.t("Предыдущая неделя", "Previous week")
                      : a.t("Следующая неделя", "Next week")),
              () -> step(n));
      arrow.setColorFilter(Design.IVORY);
      head.addView(arrow, d.sized(48, 48));
    }
    box.addView(head);
    box.addView(d.space(8));
    LocalDate start =
        (expanded ? cursor.withDayOfMonth(1) : cursor)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    LinearLayout names = d.row();
    for (int i = 0; i < 7; i++) {
      String name =
          start
              .plusDays(i)
              .getDayOfWeek()
              .getDisplayName(TextStyle.SHORT, a.locale())
              .replace(".", "");
      TextView day = d.strong(name, 12, 0xffe7e2da);
      day.setGravity(Gravity.CENTER);
      day.setSingleLine();
      day.setAutoSizeTextTypeUniformWithConfiguration(
          9, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
      names.addView(day, new LinearLayout.LayoutParams(0, d.dp(22), 1));
    }
    box.addView(names);
    int rows =
        expanded
            ? (cursor.withDayOfMonth(1).getDayOfWeek().getValue() - 1 + cursor.lengthOfMonth() + 6)
                / 7
            : 1;
    for (int r = 0; r < rows; r++) {
      LinearLayout week = d.row();
      for (int i = 0; i < 7; i++) {
        final LocalDate day = start.plusDays(r * 7 + i);
        boolean now = day.equals(today);
        FrameLayout cell = new FrameLayout(a);
        TextView date =
            d.strong(String.valueOf(day.getDayOfMonth()), 16, now ? 0xff2c200f : Design.IVORY);
        date.setGravity(Gravity.CENTER);
        date.setSingleLine();
        date.setAutoSizeTextTypeUniformWithConfiguration(
            11, 16, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        if (now) date.setBackground(d.shape(d.warm, 19));
        else if (expanded && day.getMonth() != cursor.getMonth()) date.setAlpha(.55f);
        int size = Math.min(38, (a.contentWidthDp() - 52) / 7);
        cell.addView(date, new FrameLayout.LayoutParams(d.dp(size), d.dp(size), Gravity.CENTER));
        d.tappable(
            cell,
            day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(a.locale())),
            () ->
                HomeScreen.openDay(
                    a,
                    day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()));
        week.addView(cell, new LinearLayout.LayoutParams(0, d.dp(47), 1));
      }
      box.addView(week);
    }
    if (expanded
        ? !YearMonth.from(today).equals(YearMonth.from(cursor))
        : today.isBefore(start) || today.isAfter(start.plusDays(6))) {
      TextView reset =
          d.button(
              a.t("Сегодня", "Today"),
              () -> {
                cursor = LocalDate.now();
                refresh();
              });
      reset.setTextColor(Design.IVORY);
      box.addView(reset);
    }
  }
}
