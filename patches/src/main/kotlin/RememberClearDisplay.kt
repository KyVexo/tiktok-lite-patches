package app.tiktoklitepatches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.Opcode

@Suppress("unused")
val rememberClearDisplay = bytecodePatch(
    name = "Remember clear display",
    description = "Adds an off-by-default switch to keep Clear display active when scrolling in For You.",
    default = false,
) {
    compatibleWith(tikTokLiteCompatibility)
    dependsOn(modSettingsSupport)
    execute {
        enableModSetting("rememberClearDisplayAvailable")
        val settings = "Lapp/tiktoklitepatches/extension/ModSettings;"
        val player = "LX/FEV;"
        val transition = Fingerprint(
            definingClass = "LX/OsB;",
            name = "LC",
            parameters = listOf("LX/OsC;", "Ljava/lang/String;", "Z", "Lcom/ss/android/ugc/aweme/feed/model/Aweme;"),
            returnType = "V",
        ).method
        // The native transition distinguishes explicit exits from video changes.
        transition.addInstructionsWithLabels(0, """
            move-object/from16 v0, p0
            move-object/from16 v1, p1
            sget-object v2, LX/OsC;->OPEN:LX/OsC;
            if-ne v0, v2, :check_close
            const/4 v2, 0x1
            invoke-static {v1, v2}, $settings->recordClearDisplay(Ljava/lang/String;Z)V
            goto :original
            :check_close
            sget-object v2, LX/OsC;->CLOSE:LX/OsC;
            if-ne v0, v2, :original
            const/4 v2, 0x0
            invoke-static {v1, v2}, $settings->recordClearDisplay(Ljava/lang/String;Z)V
            :original
            nop
        """.trimIndent())

        val firstFrame = Fingerprint(
            definingClass = player,
            name = "onRenderFirstFrame",
            parameters = listOf("Ljava/lang/String;", "LX/1ON;"),
            returnType = "V",
        ).method
        val end = firstFrame.instructions.indices.single { firstFrame.instructions[it].opcode == Opcode.RETURN_VOID }
        firstFrame.addInstructionsWithLabels(end, """
            invoke-static {}, $settings->shouldRestoreClearDisplay()Z
            move-result v0
            if-eqz v0, :return_frame
            invoke-virtual/range {p0 .. p0}, LX/F2a;->LIILZZL()LX/DDG;
            move-result-object v0
            sget-object v1, LX/DDG;->RECOMMEND_FEED:LX/DDG;
            if-ne v0, v1, :return_frame
            sget-object v0, LX/OsB;->L:LX/OsC;
            sget-object v1, LX/OsC;->CLOSE:LX/OsC;
            if-ne v0, v1, :apply_to_player
            move-object/from16 v0, p0
            iget-object v2, v0, LX/F2a;->LILII:Lcom/ss/android/ugc/aweme/feed/model/Aweme;
            if-eqz v2, :return_frame
            sget-object v0, LX/OsC;->OPEN:LX/OsC;
            const-string v1, "auto_hold"
            const/4 v3, 0x0
            invoke-static {v0, v1, v3, v2}, LX/OsB;->LC(LX/OsC;Ljava/lang/String;ZLcom/ss/android/ugc/aweme/feed/model/Aweme;)V
            :apply_to_player
            sget-object v0, LX/OsB;->L:LX/OsC;
            sget-object v1, LX/OsC;->OPEN:LX/OsC;
            if-ne v0, v1, :return_frame
            move-object/from16 v0, p0
            const/4 v1, 0x0
            const/4 v2, 0x1
            invoke-virtual {v0, v1, v2}, LX/FEV;->LJI(ZZ)V
            :return_frame
            nop
        """.trimIndent())

        val bindVideo = Fingerprint(
            definingClass = player,
            name = "LIILLLL",
            parameters = listOf("I", "Lcom/ss/android/ugc/aweme/feed/model/Aweme;"),
            returnType = "V",
        ).method
        val exits = bindVideo.instructions.indices.filter { bindVideo.instructions[it].opcode == Opcode.RETURN_VOID }
        for (exit in exits.asReversed()) {
            bindVideo.addInstructionsWithLabels(exit, """
                invoke-static {}, $settings->shouldRestoreClearDisplay()Z
                move-result v0
                if-eqz v0, :finish_bind
                invoke-virtual/range {p0 .. p0}, LX/F2a;->LIILZZL()LX/DDG;
                move-result-object v0
                sget-object v1, LX/DDG;->RECOMMEND_FEED:LX/DDG;
                if-ne v0, v1, :finish_bind
                sget-object v0, LX/OsB;->L:LX/OsC;
                sget-object v1, LX/OsC;->OPEN:LX/OsC;
                if-ne v0, v1, :finish_bind
                move-object/from16 v0, p0
                const/4 v1, 0x0
                const/4 v2, 0x1
                invoke-virtual {v0, v1, v2}, LX/FEV;->LJI(ZZ)V
                :finish_bind
                nop
            """.trimIndent())
        }
    }
}
