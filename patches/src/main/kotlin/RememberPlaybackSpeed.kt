package app.tiktoklitepatches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.Opcode

@Suppress("unused")
val rememberPlaybackSpeed = bytecodePatch(
    name = "Remember playback speed",
    description = "Adds an off-by-default switch to restore the last speed selected in the feed.",
    default = false,
) {
    compatibleWith(tikTokLiteCompatibility)
    dependsOn(modSettingsSupport)
    execute {
        enableModSetting("rememberPlaybackSpeedAvailable")
        val settings = "Lapp/tiktoklitepatches/extension/ModSettings;"
        val state = "LX/HdL;"
        val selectSpeed = Fingerprint(
            definingClass = "LX/HdO;",
            name = "onClick",
            parameters = listOf("Landroid/view/View;"),
            returnType = "V",
        ).method
        val update = selectSpeed.instructions.indices.single { index ->
            val method = (selectSpeed.instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
            method?.definingClass == state && method.name == "LFF"
        }
        selectSpeed.addInstructions(update + 1, "invoke-static {v5}, $settings->savePlaybackSpeed(F)V")

        val firstFrame = Fingerprint(
            definingClass = "LX/FEV;",
            name = "onRenderFirstFrame",
            parameters = listOf("Ljava/lang/String;", "LX/1ON;"),
            returnType = "V",
        ).method
        val end = firstFrame.instructions.indices.single { firstFrame.instructions[it].opcode == Opcode.RETURN_VOID }
        firstFrame.addInstructionsWithLabels(end, """
            invoke-virtual/range {p0 .. p0}, LX/F2a;->LIILZZL()LX/DDG;
            move-result-object v0
            sget-object v1, LX/DDG;->RECOMMEND_FEED:LX/DDG;
            if-ne v0, v1, :return_frame
            move-object/from16 v1, p0
            iget-object v1, v1, LX/F2a;->LILII:Lcom/ss/android/ugc/aweme/feed/model/Aweme;
            if-eqz v1, :return_frame
            invoke-virtual/range {p0 .. p0}, LX/FEV;->getPlayViewContainer()Landroid/widget/FrameLayout;
            move-result-object v0
            invoke-static {v0}, $settings->takeRestoredPlaybackSpeed(Landroid/view/View;)Ljava/lang/Float;
            move-result-object v0
            if-eqz v0, :return_frame
            invoke-virtual {v0}, Ljava/lang/Float;->floatValue()F
            move-result v0
            invoke-static {v1, v0}, $state->LFF(Lcom/ss/android/ugc/aweme/feed/model/Aweme;F)V
            :return_frame
            nop
        """.trimIndent())
    }
}
