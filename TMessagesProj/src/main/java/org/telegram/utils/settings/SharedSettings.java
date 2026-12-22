package org.telegram.utils.settings;

import org.telegram.messenger.BuildConfig;
import org.telegram.ui.ActionBar.SimpleActionBarDoneButton;
import org.telegram.utils.recorder.round.RoundVideoSession;
import org.telegram.utils.recorder.audio.AudioRecordingSession;

public final class SharedSettings {

    public static final BooleanSetting audioRecorderV2Enabled =
        BooleanSetting.of("audio_recorder_v2_enabled", BuildConfig.DEBUG_VERSION);

    public static final EnumSetting<AudioRecordingSession.NoiseSuppression> audioRecorderNoiseSuppression =
        EnumSetting.of("audio_recorder_noise_suppression", AudioRecordingSession.NoiseSuppression.DISABLED);

    public static final EnumSetting<RoundVideoSession.OutputResolution> roundVideoOutputResolution =
        EnumSetting.of("round_video_output_resolution", RoundVideoSession.OutputResolution.P480);

    public static final EnumSetting<RoundVideoSession.CameraResolution> roundVideoCameraResolution =
        EnumSetting.of("round_video_camera_resolution", RoundVideoSession.CameraResolution.HIGH);

    public static final EnumSetting<RoundVideoSession.FrameRate> roundVideoFrameRate =
        EnumSetting.of("round_video_frame_rate", RoundVideoSession.FrameRate.FPS_30);

    public static final IntSetting roundVideoVideoBitrate =
        IntSetting.of("round_video_video_bitrate", 1_200_000);

    public static final BooleanSetting roundVideoComposition =
        BooleanSetting.of("round_video_composition", true);

    public static final EnumSetting<RoundVideoSession.CameraFacing> roundVideoLastCamera =
        EnumSetting.of("round_video_last_camera", RoundVideoSession.CameraFacing.FRONT);

    public static final EnumSetting<SimpleActionBarDoneButton.Style> headerDoneButtonStyle =
        EnumSetting.of("header_done_button_style", SimpleActionBarDoneButton.Style.GLASS);

    public static final EnumSetting<SimpleActionBarDoneButton.Shape> headerDoneButtonShape =
        EnumSetting.of("header_done_button_shape", SimpleActionBarDoneButton.Shape.TEXT);

    public static final BooleanSetting nimboHidePremium =
        BooleanSetting.of("nimbo_hide_premium", true);

    public static final BooleanSetting nimboHideGifts =
        BooleanSetting.of("nimbo_hide_gifts", true);

    public static final BooleanSetting nimboHideSimilar =
        BooleanSetting.of("nimbo_hide_similar", true);

    public static final BooleanSetting nimboHideStories =
        BooleanSetting.of("nimbo_hide_stories", false);

    public static final BooleanSetting nimboHideSettingsRows =
        BooleanSetting.of("nimbo_hide_settings_rows", false);

    public static final BooleanSetting nimboHideAds =
        BooleanSetting.of("nimbo_hide_ads", false);

    public static final BooleanSetting nimboKeepDeleted =
        BooleanSetting.of("nimbo_keep_deleted", true);

    public static final BooleanSetting nimboKeepEdits =
        BooleanSetting.of("nimbo_keep_edits", true);

    public static final BooleanSetting nimboBackground =
        BooleanSetting.of("nimbo_background", true);

    /** Text of the background notification, null for the usual one. */
    public static final StringSetting nimboBackgroundText =
        StringSetting.of("nimbo_background_text", null);

    public static final BooleanSetting nimboChatPreview =
        BooleanSetting.of("nimbo_chat_preview", false);

    /** Turns the whole ghost mode on and off, the settings below choose what it hides. */
    public static final BooleanSetting nimboGhost =
        BooleanSetting.of("nimbo_ghost", false);

    public static boolean nimboGhost(BooleanSetting part) {
        return nimboGhost.get() && part.get();
    }

    public static final BooleanSetting nimboGhostRead =
        BooleanSetting.of("nimbo_ghost_read", true);

    public static final BooleanSetting nimboGhostStories =
        BooleanSetting.of("nimbo_ghost_stories", true);

    public static final BooleanSetting nimboGhostOnline =
        BooleanSetting.of("nimbo_ghost_online", true);

    public static final BooleanSetting nimboGhostTyping =
        BooleanSetting.of("nimbo_ghost_typing", true);

    /** Rules of NimboFilter, one per line. */
    public static final StringSetting nimboFilters =
        StringSetting.of("nimbo_filters", null);

    /** Ghost mode: tell the server we are offline again after anything that put us online. */
    public static final BooleanSetting nimboGhostOffline =
        BooleanSetting.of("nimbo_ghost_offline", true);

    /** Ghost mode: sending a message or a reaction still marks that chat as read. */
    public static final BooleanSetting nimboGhostReadOnAction =
        BooleanSetting.of("nimbo_ghost_read_on_action", false);

    /** Ghost mode: messages go out as scheduled ones a few seconds later, which never shows us online. */
    public static final BooleanSetting nimboGhostDelay =
        BooleanSetting.of("nimbo_ghost_delay", false);

    /** Copy the downloaded file of a message deleted by someone else, so clearing the cache does not lose it. */
    public static final BooleanSetting nimboKeepMedia =
        BooleanSetting.of("nimbo_keep_media", true);

    /** Remember when our messages were read, for the details dialog. */
    public static final BooleanSetting nimboReadDates =
        BooleanSetting.of("nimbo_read_dates", true);

    /** Remember when people who hide their last seen were last seen online. */
    public static final BooleanSetting nimboLastOnline =
        BooleanSetting.of("nimbo_last_online", false);

    public static final BooleanSetting nimboDeletedTranslucent =
        BooleanSetting.of("nimbo_deleted_translucent", true);

    /** Color of the trash mark on kept messages, 0 for the theme's own. */
    public static final IntSetting nimboDeletedColor =
        IntSetting.of("nimbo_deleted_color", 0);

    /** The arc over avatars and the sky in the header, color 0 means our own. */
    public static final BooleanSetting nimboHalo =
        BooleanSetting.of("nimbo_halo", true);
    public static final IntSetting nimboHaloColor =
        IntSetting.of("nimbo_halo_color", 0);
    public static final BooleanSetting nimboSky =
        BooleanSetting.of("nimbo_sky", true);
    public static final IntSetting nimboSkyColor =
        IntSetting.of("nimbo_sky_color", 0);

    /** Premium features that need nothing from the server, shown as if the account had Premium. */
    public static final BooleanSetting nimboLocalPremium =
        BooleanSetting.of("nimbo_local_premium", false);

    private SharedSettings() {
    }
}
