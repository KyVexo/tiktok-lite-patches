package app.tiktoklitepatches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.patch.bytecodePatch

@Suppress("unused")
val doubleTapPlayback = bytecodePatch(
    name = "Double tap to pause or resume",
    description = "Adds an off-by-default switch to toggle playback by double tapping the video.",
    default = false,
) {
    compatibleWith(tikTokLiteCompatibility)
    dependsOn(modSettingsSupport)
    execute {
        enableModSetting("doubleTapPlaybackAvailable")

        Fingerprint(
            definingClass = "LX/FET;",
            name = "LFFLLL",
            parameters = listOf("Ljava/lang/Float;", "Ljava/lang/Float;"),
            returnType = "V",
        ).method.addInstructionsWithLabels(0, """
            invoke-static {}, Lapp/tiktoklitepatches/extension/ModSettings;->doubleTapPlaybackEnabled()Z
            move-result v0
            if-eqz v0, :original_gesture
            iget-object v0, p0, LX/FET;->L:LX/FEV;
            invoke-static {v0}, LX/FEV;->LILZZLLZL(LX/FEV;)LX/IQW;
            move-result-object v0
            if-eqz v0, :original_gesture
            invoke-interface {v0}, LX/IQW;->isPlaying()Z
            move-result p1
            iget-object v0, p0, LX/FET;->L:LX/FEV;
            if-eqz p1, :resume
            invoke-virtual {v0}, LX/FEV;->LJLJL()V
            return-void
            :resume
            invoke-virtual {v0}, LX/FEV;->LLD()V
            return-void
            :original_gesture
            nop
        """.trimIndent())
    }
}
