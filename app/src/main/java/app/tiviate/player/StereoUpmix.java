package app.tiviate.player;

import androidx.media3.common.C;
import androidx.media3.common.audio.BaseAudioProcessor;
import androidx.media3.common.util.UnstableApi;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.function.IntPredicate;
import java.util.function.IntSupplier;

/** Matrix surround or full stereo upmix of interleaved stereo PCM16 to Android 5.1. One output frame per input frame. */
@UnstableApi
final class StereoUpmix extends BaseAudioProcessor {
    private final boolean fullStereo;
    private final IntSupplier rearPercent;
    private final IntPredicate supports51;
    private final ByteBuffer partial = ByteBuffer.allocate(4).order(ByteOrder.nativeOrder());
    private float[] delay = new float[0];
    private int cursor, leftDelay;
    private float alpha, bass1, bass2;

    StereoUpmix(boolean fullStereo, IntSupplier rearPercent, IntPredicate supports51) {
        this.fullStereo = fullStereo;
        this.rearPercent = rearPercent;
        this.supports51 = supports51;
    }

    @Override protected AudioFormat onConfigure(AudioFormat in) {
        if (in.encoding != C.ENCODING_PCM_16BIT || in.channelCount != 2
                || in.sampleRate < 8000 || in.sampleRate > 192000 || !supports51.test(in.sampleRate)) {
            return AudioFormat.NOT_SET;
        }
        return new AudioFormat(in.sampleRate, 6, C.ENCODING_PCM_16BIT);
    }

    @Override protected void onFlush(StreamMetadata metadata) {
        // configure() can run while the old stream is still draining. Change state only on flush.
        partial.clear();
        cursor = 0;
        bass1 = bass2 = 0;
        if (outputAudioFormat == AudioFormat.NOT_SET) return;
        int rate = outputAudioFormat.sampleRate;
        alpha = (float) (1 - Math.exp(-2 * Math.PI * 120 / rate));
        if (fullStereo) return;
        leftDelay = rate * 12 / 1000;
        int rightDelay = rate * 17 / 1000;
        if (delay.length != rightDelay) delay = new float[rightDelay];
        else Arrays.fill(delay, 0f);
    }

    @Override protected void onReset() {
        partial.clear();
        delay = new float[0];
        bass1 = bass2 = 0;
        cursor = 0;
    }

    @Override public void queueInput(ByteBuffer input) {
        // Snapshot once per buffer so a live adjustment always applies to both speakers together.
        int percent = fullStereo ? Math.max(50, Math.min(100, rearPercent.getAsInt())) : 0;
        int frames = (partial.position() + input.remaining()) / 4;
        ByteBuffer output = replaceOutputBuffer(frames * 12);
        if (partial.position() != 0) {
            while (input.hasRemaining() && partial.hasRemaining()) partial.put(input.get());
            if (!partial.hasRemaining()) {
                partial.flip();
                writeFrame(partial.getShort(), partial.getShort(), percent, output);
                partial.clear();
            }
        }
        while (input.remaining() >= 4) writeFrame(input.getShort(), input.getShort(), percent, output);
        while (input.hasRemaining()) partial.put(input.get());
        output.flip();
    }

    private void writeFrame(int left, int right, int percent, ByteBuffer out) {
        float mid = (left + right) * 0.5f;
        // Two low-pass stages. Keep the synthetic LFE low to allow for playback gain.
        bass1 += alpha * (mid - bass1);
        bass2 += alpha * (bass1 - bass2);
        // FL, FR, FC, LFE, BL, BR.
        short frontLeft = (short) (left * 0.68f);
        short frontRight = (short) (right * 0.68f);
        out.putShort(frontLeft);
        out.putShort(frontRight);
        out.putShort((short) (mid * 0.60f));
        out.putShort((short) (bass2 * 0.18f));
        if (fullStereo) {
            // Mirror each front channel immediately, including centred commentary.
            out.putShort((short) (frontLeft * percent / 100));
            out.putShort((short) (frontRight * percent / 100));
            return;
        }
        // Unequal delays spread ambience without sending centred dialogue to the rear.
        int tap = cursor - leftDelay;
        if (tap < 0) tap += delay.length;
        out.putShort((short) (delay[tap] * 0.45f));
        out.putShort((short) (-delay[cursor] * 0.45f));
        delay[cursor] = (left - right) * 0.5f;
        if (++cursor == delay.length) cursor = 0;
    }
}
