package com.khepilabs.khepitube.mobile.ui.settings;

import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;

import com.liskovsoft.appupdatechecker2.AppUpdateChecker;
import com.liskovsoft.sharedutils.helpers.AppInfoHelpers;
import com.khepilabs.khepitube.common.app.presenters.dialogs.AppUpdatePresenter;
import com.khepilabs.khepitube.common.misc.DiagnosticLog;
import com.khepilabs.khepitube.common.utils.Utils;
import com.khepilabs.khepitube.tv.R;
import com.khepilabs.khepitube.mobile.ui.about.AboutShareRows;
import com.khepilabs.khepitube.mobile.ui.common.ThemeMode;

import com.khepilabs.khepitube.mobile.ui.common.BatterySaver;

import java.util.ArrayList;
import java.util.List;

/**
 * The phone Settings tree (issue #2), modelled on YouTube's: a top level of sections with icons,
 * each opening one short page. Pages are built on demand from the prefs classes; page ids are plain
 * strings so a recreated screen rebuilds the same pages.
 *
 * <pre>
 * Settings
 *   [ Search settings ]          (SettingsSearchFragment: every row of every page)
 *   App:    General · Customization · Feeds · History and privacy · Downloads · Notifications
 *   Video:  Playback · Video quality · Audio quality · Captions · SponsorBlock · DeArrow
 *   Other:  Backup and restore · Advanced · About
 * </pre>
 */
public final class SettingsPages {
    public static final String ROOT = "root";
    public static final String GENERAL = "general";
    public static final String CUSTOMIZE = "customize";
    public static final String CUSTOMIZE_THEME = "customize_theme";
    public static final String CUSTOMIZE_LISTS = "customize_lists";
    public static final String CUSTOMIZE_PLAYER = "customize_player";
    public static final String CUSTOMIZE_BARS = "customize_bars";
    public static final String CUSTOMIZE_EFFECTS = "customize_effects";
    public static final String FEEDS = "feeds";
    public static final String FEEDS_TABS = "feeds_tabs";
    public static final String FEEDS_HIDDEN = "feeds_hidden";
    public static final String FEEDS_MENU = "feeds_menu";
    public static final String PLAYER_BUTTONS = "player_buttons";
    public static final String PRIVACY = "privacy";
    public static final String PLAYBACK = "playback";
    public static final String QUALITY = "quality";
    public static final String AUDIO = "audio";
    public static final String CAPTIONS = "captions";
    public static final String SPONSORBLOCK = "sponsorblock";
    public static final String DEARROW = "dearrow";
    public static final String DOWNLOADS = "downloads";
    public static final String NOTIFICATIONS = "notifications";
    public static final String DISCORD = "discord"; // MEETUBE(discord)
    public static final String BACKUP = "backup";
    public static final String STORAGE = "storage";
    public static final String BATTERY = "battery";
    public static final String ADVANCED = "advanced";
    public static final String LOCAL_MEDIA = "local_media";
    public static final String ABOUT = "about";
    public static final String TV_INSTALL = "tv_install";
    public static final String ABOUT_REPORTERS = "about_reporters";
    public static final String ABOUT_CONTRIBUTORS = "about_contributors";

    /** A built page: its title and rows. */
    public static final class Page {
        final CharSequence title;
        final List<SettingsRow> rows;

        Page(CharSequence title, List<SettingsRow> rows) {
            this.title = title;
            this.rows = rows;
        }
    }

    private SettingsPages() {
    }

    private static Page withHero(Page page, @androidx.annotation.DrawableRes int leftIcon,
                                 @androidx.annotation.DrawableRes int rightIcon) {
        SettingsHeroTiles.promoteTopTwo(page.rows, leftIcon, rightIcon);
        return page;
    }

    @NonNull
    static Page build(@NonNull Context context, @NonNull String id) {
        switch (id) {
            case GENERAL:
                return AppPages.general(context);
            case CUSTOMIZE:
                return AppPages.customize(context);
            case CUSTOMIZE_THEME:
                return AppPages.customizeTheme(context);
            case CUSTOMIZE_LISTS:
                return AppPages.customizeLists(context);
            case CUSTOMIZE_PLAYER:
                return AppPages.customizePlayer(context);
            case CUSTOMIZE_BARS:
                return AppPages.customizeBars(context);
            case CUSTOMIZE_EFFECTS:
                return AppPages.customizeEffects(context);
            case FEEDS:
                return withHero(AppPages.feeds(context), R.drawable.ic_settings_feeds, R.drawable.ic_settings_customize);
            case FEEDS_TABS:
                return AppPages.tabs(context);
            case FEEDS_HIDDEN:
                return AppPages.hidden(context);
            case FEEDS_MENU:
                return AppPages.videoMenu(context);
            case PLAYER_BUTTONS:
                return AppPages.playerButtons(context);
            case PRIVACY:
                return withHero(AppPages.privacy(context), R.drawable.ic_settings_privacy, R.drawable.ic_settings_general);
            case PLAYBACK:
                return withHero(PlayerPages.playback(context), R.drawable.ic_settings_playback, R.drawable.ic_settings_quality);
            case QUALITY:
                return withHero(PlayerPages.quality(context), R.drawable.ic_settings_quality, R.drawable.ic_settings_playback);
            case AUDIO:
                return withHero(PlayerPages.audio(context), R.drawable.ic_settings_audio, R.drawable.ic_settings_playback);
            case CAPTIONS:
                return withHero(PlayerPages.captions(context), R.drawable.ic_settings_captions, R.drawable.ic_settings_customize);
            case SPONSORBLOCK:
                return withHero(PlayerPages.sponsorBlock(context), R.drawable.ic_settings_sponsorblock, R.drawable.ic_settings_playback);
            case DEARROW:
                return withHero(PlayerPages.deArrow(context), R.drawable.ic_settings_dearrow, R.drawable.ic_settings_customize);
            case DOWNLOADS:
                return DownloadPages.downloads(context);
            case NOTIFICATIONS:
                return NotificationPages.notifications(context);
            case BACKUP:
                return AppPages.backup(context);
            case STORAGE:
                return StoragePage.page(context);
            case BATTERY:
                return battery(context);
            case ADVANCED:
                return withHero(PlayerPages.advanced(context), R.drawable.ic_settings_advanced, R.drawable.ic_settings_general);
            case LOCAL_MEDIA:
                return localMedia(context);
            case ABOUT:
                return about(context);
            case ABOUT_REPORTERS:
                return AboutPeople.reporters(context);
            case ABOUT_CONTRIBUTORS:
                return AboutPeople.contributors(context);
            case ROOT:
            default:
                return root(context);
        }
    }

    private static Page root(Context context) {
        List<SettingsRow> rows = new ArrayList<>();

        rows.add(SettingsRow.page(R.drawable.ic_settings_general, context.getString(R.string.mobile_settings_general),
                context.getString(R.string.mobile_settings_general_summary), GENERAL));
        rows.add(SettingsRow.page(R.drawable.ic_settings_customize, context.getString(R.string.mobile_settings_customize),
                context.getString(R.string.mobile_settings_customize_summary), CUSTOMIZE)
                .summary(() -> customizeSummary(context)));
        SettingsHeroTiles.promoteTopTwo(rows, R.drawable.ic_settings_general, R.drawable.ic_settings_customize);
        rows.add(SettingsRow.header("App preferences"));
        rows.add(SettingsRow.page(R.drawable.ic_menu_folder, "Local Media Player",
                "Gestures, speed, orientation and playback", LOCAL_MEDIA));
        rows.add(SettingsRow.page(R.drawable.ic_settings_feeds, context.getString(R.string.mobile_settings_feeds),
                context.getString(R.string.mobile_settings_feeds_summary), FEEDS));
        rows.add(SettingsRow.page(R.drawable.ic_settings_privacy, context.getString(R.string.mobile_settings_privacy),
                context.getString(R.string.mobile_settings_privacy_summary), PRIVACY));
        rows.add(SettingsRow.page(R.drawable.ic_nav_downloads_outline, context.getString(R.string.header_downloads),
                context.getString(R.string.mobile_settings_downloads_summary), DOWNLOADS));
        rows.add(SettingsRow.page(R.drawable.ic_about_notifications, context.getString(R.string.mobile_settings_notifications),
                null, NOTIFICATIONS).summary(() -> NotificationPages.summary(context)));

        rows.add(SettingsRow.header(context.getString(R.string.mobile_settings_group_video)));
        rows.add(SettingsRow.page(R.drawable.ic_settings_playback, context.getString(R.string.mobile_settings_playback),
                context.getString(R.string.mobile_settings_playback_summary), PLAYBACK));
        rows.add(SettingsRow.page(R.drawable.ic_settings_quality, context.getString(R.string.mobile_settings_quality),
                null, QUALITY).summary(() -> PlayerPages.qualitySummary(context)));
        rows.add(SettingsRow.page(R.drawable.ic_settings_audio, context.getString(R.string.mobile_settings_audio_quality),
                context.getString(R.string.mobile_settings_audio_quality_summary), AUDIO));
        rows.add(SettingsRow.page(R.drawable.ic_settings_captions, context.getString(R.string.mobile_settings_captions),
                context.getString(R.string.mobile_settings_captions_summary), CAPTIONS));
        rows.add(SettingsRow.page(R.drawable.ic_settings_sponsorblock, context.getString(R.string.content_block_provider),
                null, SPONSORBLOCK).summary(() -> PlayerPages.sponsorBlockSummary(context)));
        rows.add(SettingsRow.page(R.drawable.ic_settings_dearrow, context.getString(R.string.dearrow_provider),
                null, DEARROW).summary(() -> PlayerPages.deArrowSummary(context)));

        rows.add(SettingsRow.header(context.getString(R.string.mobile_settings_group_other)));
        rows.add(SettingsRow.page(R.drawable.ic_settings_about, context.getString(R.string.mobile_settings_about),
                versionLine(context), ABOUT));

        return new Page(context.getString(R.string.header_settings), rows);
    }

    private static Page localMedia(Context context) {
        List<SettingsRow> rows = new ArrayList<>();
        rows.add(SettingsRow.toggle("Brightness gesture", "Swipe vertically on the left side",
                () -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.isBrightnessGesture(context),
                on -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setBrightnessGesture(context, on)));
        rows.add(SettingsRow.toggle("Volume gesture", "Swipe vertically on the right side",
                () -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.isVolumeGesture(context),
                on -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setVolumeGesture(context, on)));
        SettingsHeroTiles.promoteTopTwo(rows, R.drawable.ic_settings_customize, R.drawable.ic_settings_audio);
        rows.add(SettingsRow.header("Gestures"));
        rows.add(SettingsRow.toggle("Seek gesture", "Swipe horizontally to scrub",
                () -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.isSeekGesture(context),
                on -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setSeekGesture(context, on)));
        rows.add(SettingsRow.toggle("Pinch to zoom", "Pinch out to zoom, pinch in to fit",
                () -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.isPinchZoom(context),
                on -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setPinchZoom(context, on)));

        rows.add(SettingsRow.header("Playback"));
        rows.add(SettingsRow.<Integer>choice("Double-tap seek")
                .option("5 seconds", 5)
                .option("10 seconds", 10)
                .option("15 seconds", 15)
                .option("30 seconds", 30)
                .bind(() -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.doubleTapSeconds(context),
                        sec -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setDoubleTapSeconds(context, sec)));
        rows.add(SettingsRow.<Float>choice("Default speed")
                .option("0.5x", 0.5f)
                .option("0.75x", 0.75f)
                .option("1.0x", 1.0f)
                .option("1.25x", 1.25f)
                .option("1.5x", 1.5f)
                .option("2.0x", 2.0f)
                .bind(() -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.defaultSpeed(context),
                        sp -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setDefaultSpeed(context, sp)));
        rows.add(SettingsRow.toggle("Autoplay next", "Automatically play next local file",
                () -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.isAutoplayNext(context),
                on -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setAutoplayNext(context, on)));
        rows.add(SettingsRow.<Integer>choice("Default orientation")
                .option("Auto (Sensor)", 0)
                .option("Landscape", 1)
                .option("Portrait", 2)
                .bind(() -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.orientation(context),
                        ori -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setOrientation(context, ori)));

        rows.add(SettingsRow.header("Local media"));
        rows.add(SettingsRow.toggle("Hide voice notes and recordings",
                "Chat app, recorder and ringtone folders",
                () -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.hideVoiceNotes(context),
                on -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setHideVoiceNotes(context, on)));
        rows.add(SettingsRow.<Integer>choice("Hide audio shorter than")
                .option("Show every length", 0)
                .option("30 seconds", 30)
                .option("60 seconds", 60)
                .option("2 minutes", 120)
                .bind(() -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.hideAudioShorterSec(context),
                        sec -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setHideAudioShorterSec(context, sec)));
        rows.add(SettingsRow.<Integer>choice("Hide video shorter than")
                .option("Show every length", 0)
                .option("15 seconds", 15)
                .option("30 seconds", 30)
                .option("60 seconds", 60)
                .bind(() -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.hideVideoShorterSec(context),
                        sec -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setHideVideoShorterSec(context, sec)));

        rows.add(SettingsRow.header("Appearance & Display"));
        rows.add(SettingsRow.toggle("Show file extensions",
                "Display file format extensions (.mp4, .mkv, .mp3)",
                () -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.showFileExtensions(context),
                on -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setShowFileExtensions(context, on)));
        rows.add(SettingsRow.toggle("Show file sizes",
                "Display size under media items",
                () -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.showFileSizes(context),
                on -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setShowFileSizes(context, on)));

        rows.add(SettingsRow.header("Local Playback"));
        rows.add(SettingsRow.toggle("Resume playback",
                "Continue playing local media from last position",
                () -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.resumePlayback(context),
                on -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setResumePlayback(context, on)));
        rows.add(SettingsRow.toggle("Continue watching shelf",
                "Show recently played local videos at the top",
                () -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.continueWatchingShelf(context),
                on -> com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.setContinueWatchingShelf(context, on)));

        rows.add(SettingsRow.header("Hidden folders"));
        java.util.Set<String> hidden = com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.hiddenFolders(context);
        rows.add(SettingsRow.action("Hidden folders",
                hidden.isEmpty() ? "No hidden folders" : hidden.size() + " hidden folder(s) — tap to manage",
                page -> {
                    Context ctx = page.requireContext();
                    java.util.List<String> list = new java.util.ArrayList<>(
                            com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.hiddenFolders(ctx));
                    if (list.isEmpty()) {
                        com.khepilabs.khepitube.mobile.ui.common.MobileSnackbar.show(ctx, "No hidden folders");
                        return;
                    }
                    new androidx.appcompat.app.AlertDialog.Builder(ctx)
                            .setTitle("Tap a folder to unhide")
                            .setItems(list.toArray(new String[0]), (d, which) -> {
                                com.khepilabs.khepitube.mobile.ui.localplayer.MajaLocalPlayerPrefs.unhideFolder(ctx, list.get(which));
                                com.khepilabs.khepitube.mobile.ui.common.MobileSnackbar.show(ctx, "Unhidden: " + list.get(which));
                            })
                            .setNegativeButton("Close", null)
                            .show();
                }));
        return new Page("Local media", rows);
    }

    /** MEETUBE(issue #93): what Battery Saver does to the effects. */
    private static Page battery(Context context) {
        List<SettingsRow> rows = new ArrayList<>();
        rows.add(SettingsRow.toggle(context.getString(R.string.mobile_settings_battery_manual),
                context.getString(R.string.mobile_settings_battery_manual_summary),
                () -> BatterySaver.isManual(context), on -> BatterySaver.setManual(context, on)));
        rows.add(SettingsRow.<Integer>choice(context.getString(R.string.mobile_settings_battery_when))
                .option(context.getString(R.string.mobile_settings_battery_light),
                        context.getString(R.string.mobile_settings_battery_light_desc), BatterySaver.LIGHT)
                .option(context.getString(R.string.mobile_settings_battery_keep),
                        context.getString(R.string.mobile_settings_battery_keep_desc), BatterySaver.KEEP)
                .bind(() -> BatterySaver.mode(context), mode -> BatterySaver.setMode(context, mode)));
        rows.add(SettingsRow.note(context.getString(R.string.mobile_settings_battery_note)));
        return new Page(context.getString(R.string.mobile_settings_battery), rows);
    }

    /** "Dark theme, tabs, ...": the theme is what people open Customization for most. */
    private static CharSequence customizeSummary(Context context) {
        int theme = ThemeMode.get();
        String themeLabel = context.getString(theme == ThemeMode.LIGHT ? R.string.mobile_settings_theme_light_short
                : theme == ThemeMode.DARK ? R.string.mobile_settings_theme_dark_short : R.string.mobile_settings_theme_system_short);
        return context.getString(R.string.mobile_settings_customize_summary_value, themeLabel);
    }

    private static String versionLine(Context context) {
        return context.getString(R.string.app_name) + " " + AppInfoHelpers.getAppVersionName(context);
    }

    private static Page about(Context context) {
        List<SettingsRow> rows = new ArrayList<>();

        rows.add(SettingsRow.custom(context.getString(R.string.mobile_about_dev_name), SettingsPages::aboutCard));
        rows.add(icon(R.drawable.ic_mobile_update, SettingsRow.action(context.getString(R.string.check_for_updates),
                versionLine(context), page -> {
                    if (AppUpdatePresenter.isInAppUpdatesDisabled()) {
                        com.khepilabs.khepitube.mobile.ui.common.MobileSnackbar.show(page.requireContext(),
                                versionLine(page.requireContext()) + " — Up to date");
                    } else {
                        AppUpdatePresenter.instance(page.requireContext()).start(true);
                    }
                })));

        if (com.khepilabs.khepitube.tv.BuildConfig.DEBUG && !AppUpdatePresenter.isInAppUpdatesDisabled()) {
            rows.add(icon(R.drawable.ic_mobile_update, SettingsRow.action("Test updater (Debug)",
                    "Check GitHub feed, custom manifest URL, or simulate update", page -> {
                        Context ctx = page.requireContext();
                        String[] opts = {"Check GitHub release now", "Simulate update found (UI test)", "Test custom manifest URL"};
                        new androidx.appcompat.app.AlertDialog.Builder(ctx)
                                .setTitle("Debug Updater Test")
                                .setItems(opts, (d, which) -> {
                                    if (which == 0) {
                                        com.khepilabs.khepitube.mobile.update.AppUpdates.instance(ctx).check();
                                        com.khepilabs.khepitube.mobile.ui.update.MobileUpdateActivity.startCheck(ctx);
                                    } else if (which == 1) {
                                        com.khepilabs.khepitube.mobile.update.AppUpdates.instance(ctx).simulateDebugUpdate();
                                        com.khepilabs.khepitube.mobile.ui.update.MobileUpdateActivity.start(ctx);
                                    } else {
                                        android.widget.EditText input = new android.widget.EditText(ctx);
                                        input.setHint("https://.../maja.json");
                                        input.setText("https://github.com/itz-madan/Maja_Player/releases/latest/download/maja.json");
                                        new androidx.appcompat.app.AlertDialog.Builder(ctx)
                                                .setTitle("Manifest JSON URL")
                                                .setView(input)
                                                .setPositiveButton("Check", (dd, w) -> {
                                                    com.khepilabs.khepitube.mobile.update.AppUpdates.instance(ctx)
                                                            .checkWithCustomUrl(input.getText().toString());
                                                    com.khepilabs.khepitube.mobile.ui.update.MobileUpdateActivity.start(ctx);
                                                })
                                                .setNegativeButton("Cancel", null)
                                                .show();
                                    }
                                })
                                .show();
                    })));
        }

        if (!AppUpdatePresenter.isInAppUpdatesDisabled()) {
            AppUpdateChecker checker = new AppUpdateChecker(context, null);
            rows.add(icon(R.drawable.ic_about_notifications, SettingsRow.toggle(context.getString(R.string.check_updates_auto),
                    context.getString(R.string.mobile_settings_update_notify_summary),
                    checker::isUpdateCheckEnabled, on -> {
                        checker.setUpdateCheckEnabled(on);
                        com.khepilabs.khepitube.mobile.update.UpdateNotifyWorker.schedule(context);
                    })));
            com.khepilabs.khepitube.mobile.update.AppUpdates updates = com.khepilabs.khepitube.mobile.update.AppUpdates.instance(context);
            rows.add(icon(R.drawable.ic_about_campaign, SettingsRow.toggle(context.getString(R.string.mobile_settings_update_prompt),
                    context.getString(R.string.mobile_settings_update_prompt_summary),
                    () -> !updates.isPromptOff(), on -> updates.setPromptOff(!on))));
        }

        rows.add(SettingsRow.divider());
        rows.add(SettingsRow.page(R.drawable.ic_settings_advanced, context.getString(R.string.mobile_settings_advanced),
                context.getString(R.string.mobile_settings_advanced_summary), ADVANCED));
        rows.add(icon(R.drawable.ic_about_code, SettingsRow.action("Diagnostic log",
                null, page -> DiagnosticLog.share(page.requireContext()))));
        rows.add(SettingsRow.header("Credits"));
        rows.add(icon(R.drawable.ic_about_code, SettingsRow.action("MAJA (itz-madan)",
                "github.com/itz-madan/Maja_Player",
                page -> Utils.openLinkExt(page.requireContext(), "https://github.com/itz-madan/Maja_Player"))));
        rows.add(icon(R.drawable.ic_about_code, SettingsRow.action("MeeTube (yashoncode)",
                "Mobile UI & features base · github.com/yashoncode/meetube",
                page -> Utils.openLinkExt(page.requireContext(), "https://github.com/yashoncode/meetube"))));
        rows.add(icon(R.drawable.ic_about_code, SettingsRow.action("SmartTube (yuliskov)",
                "Player & YouTube backend · github.com/yuliskov/SmartTube",
                page -> Utils.openLinkExt(page.requireContext(), "https://github.com/yuliskov/SmartTube"))));
        rows.add(icon(R.drawable.ic_menu_folder, SettingsRow.action("NextPlayer (anilbeesetti)",
                "Local media player · github.com/anilbeesetti/nextplayer",
                page -> Utils.openLinkExt(page.requireContext(), "https://github.com/anilbeesetti/nextplayer"))));
        rows.add(icon(R.drawable.ic_about_code, SettingsRow.action("Backdrop (Kyant0)",
                "Liquid glass effect · github.com/Kyant0/Backdrop",
                page -> Utils.openLinkExt(page.requireContext(), "https://github.com/Kyant0/Backdrop"))));
        rows.add(icon(R.drawable.ic_about_code, SettingsRow.action("AutoEq (jaakkopasanen)",
                "Headphone EQ profiles · github.com/jaakkopasanen/AutoEq",
                page -> Utils.openLinkExt(page.requireContext(), "https://github.com/jaakkopasanen/AutoEq"))));
        rows.add(icon(R.drawable.ic_about_gavel, SettingsRow.action(context.getString(R.string.about_license),
                context.getString(R.string.about_license_name),
                page -> Utils.openLinkExt(page.requireContext(), context.getString(R.string.about_license_url)))));
        return new Page(context.getString(R.string.about_app, context.getString(R.string.app_name)), rows);
    }

    /** MEETUBE(about): an About row's icon, in the same glass bead as the top level's. */
    private static SettingsRow icon(@androidx.annotation.DrawableRes int icon, SettingsRow row) {
        row.icon = icon;
        return row;
    }

    /**
     * MEETUBE(about): who makes MeeTube - the GitHub photo, name and handle (each opens the profile),
     * the coffee pill, and Star, Share and Send log as glass buttons.
     */
    private static android.view.View aboutCard(@NonNull android.view.ViewGroup parent, @NonNull SettingsAdapter.Listener page) {
        Context context = parent.getContext();
        android.view.View card = android.view.LayoutInflater.from(context)
                .inflate(R.layout.item_mobile_about_header, parent, false);
        float d = context.getResources().getDisplayMetrics().density;
        android.graphics.drawable.GradientDrawable heroBg = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF2B194D, 0xFF14182B, 0xFF0E3230});
        heroBg.setCornerRadius(20 * d);
        heroBg.setStroke(Math.round(1.2f * d), 0x66A78BFA);
        card.setBackground(heroBg);
        android.view.View.OnClickListener profile = v -> Utils.openLinkExt(context, context.getString(R.string.mobile_about_dev_url));
        for (int id : new int[] {R.id.about_avatar, R.id.about_name, R.id.about_handle}) {
            card.findViewById(id).setOnClickListener(profile);
        }
        card.findViewById(R.id.about_avatar).setContentDescription(context.getString(R.string.mobile_about_made_by,
                context.getString(R.string.mobile_about_dev_name)));
        card.findViewById(R.id.about_star).setOnClickListener(v -> AboutShareRows.star(context));
        card.findViewById(R.id.about_share).setOnClickListener(v -> AboutShareRows.share(context));
        card.findViewById(R.id.about_log).setOnClickListener(v -> {
            String ver = AppInfoHelpers.getAppVersionName(context);
            String body = "### Bug / Log Report\n"
                    + "- **App**: MAJA " + ver + "\n"
                    + "- **Device**: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + "\n"
                    + "- **Android**: " + android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")\n\n"
                    + "### Description\nDescribe what happened here...\n";
            String url = android.net.Uri.parse("https://github.com/itz-madan/Maja_Player/issues/new")
                    .buildUpon()
                    .appendQueryParameter("title", "[Bug] MAJA " + ver)
                    .appendQueryParameter("body", body)
                    .build()
                    .toString();
            Utils.openLinkExt(context, url);
        });
        ((android.widget.TextView) card.findViewById(R.id.about_terminal)).setText(androidx.core.text.HtmlCompat.fromHtml(
                context.getString(R.string.mobile_about_coffee_note), androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY));
        // A view animation, not an animator: it only runs while the card is drawn.
        android.view.animation.AlphaAnimation blink = new android.view.animation.AlphaAnimation(1f, 0f);
        blink.setDuration(1060);
        blink.setRepeatCount(android.view.animation.Animation.INFINITE);
        blink.setInterpolator(t -> t < 0.5f ? 0f : 1f);
        card.findViewById(R.id.about_cursor).startAnimation(blink);
        TiltParallax.attach((android.view.ViewGroup) card, card.findViewById(R.id.about_avatar), card.findViewById(R.id.about_name),
                card.findViewById(R.id.about_handle), card.findViewById(R.id.about_terminal_box),
                card.findViewById(R.id.about_coffee), card.findViewById(R.id.about_buttons));
        return card;
    }
}
