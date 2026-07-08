package com.leaguepings;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import lombok.extern.slf4j.Slf4j;

/**
 * Short synthesized chimes, one per ping type, in the spirit of League's ping
 * sounds. Rendered to PCM on first use so the repo ships no audio assets.
 */
@Slf4j
@Singleton
class PingSounds
{
	private static final float SAMPLE_RATE = 44100f;
	private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

	private final ScheduledExecutorService executor;
	private final Map<PingType, byte[]> pcmCache = new ConcurrentHashMap<>();

	@Inject
	PingSounds(ScheduledExecutorService executor)
	{
		this.executor = executor;
	}

	void play(PingType type, int volumePercent)
	{
		if (volumePercent <= 0)
		{
			return;
		}
		executor.execute(() -> doPlay(type, volumePercent));
	}

	private void doPlay(PingType type, int volumePercent)
	{
		try
		{
			byte[] pcm = pcmCache.computeIfAbsent(type, PingSounds::render);
			Clip clip = AudioSystem.getClip();
			clip.open(FORMAT, pcm, 0, pcm.length);
			if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN))
			{
				FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
				float db = (float) (20.0 * Math.log10(Math.max(0.02, volumePercent / 100.0)));
				gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
			}
			clip.addLineListener(event ->
			{
				if (event.getType() == LineEvent.Type.STOP)
				{
					clip.close();
				}
			});
			clip.start();
		}
		catch (Exception ex)
		{
			log.debug("Unable to play ping sound", ex);
		}
	}

	/**
	 * A note slides from startHz to endHz over durationMs.
	 */
	private static double[] note(double startHz, double endHz, int durationMs, double volume)
	{
		return new double[]{startHz, endHz, durationMs, volume};
	}

	private static double[][] notesFor(PingType type)
	{
		// pitch register is the mnemonic: melee low, ranged mid, magic high
		switch (type)
		{
			case PRAY_MELEE: // low, sturdy double thump
				return new double[][]{note(330, 330, 100, 1.0), note(247, 247, 190, 1.0)};
			case PRAY_RANGED: // mid rising slide + confirm
				return new double[][]{note(523, 784, 140, 0.9), note(880, 880, 130, 0.9)};
			case PRAY_MAGIC: // high sparkle
				return new double[][]{note(1319, 1319, 60, 0.8), note(1976, 1976, 150, 0.85)};
			case DANGER: // falling alarm interval
			default:
				return new double[][]{note(988, 988, 120, 1.0), note(699, 699, 180, 1.0)};
		}
	}

	private static byte[] render(PingType type)
	{
		double[][] notes = notesFor(type);
		int gapMs = 25;
		int tailMs = 40;

		int totalSamples = 0;
		for (double[] n : notes)
		{
			totalSamples += (int) (SAMPLE_RATE * (n[2] + gapMs) / 1000.0);
		}
		totalSamples += (int) (SAMPLE_RATE * tailMs / 1000.0);

		byte[] out = new byte[totalSamples * 2];
		int cursor = 0;

		for (double[] n : notes)
		{
			double startHz = n[0];
			double endHz = n[1];
			int samples = (int) (SAMPLE_RATE * n[2] / 1000.0);
			double vol = n[3];
			double phase = 0;

			for (int i = 0; i < samples; i++)
			{
				double progress = (double) i / samples;
				double hz = startHz + (endHz - startHz) * progress;
				phase += 2 * Math.PI * hz / SAMPLE_RATE;

				// a few harmonics so it doesn't sound like a bare sine
				double wave = Math.sin(phase) + 0.35 * Math.sin(2 * phase) + 0.12 * Math.sin(3 * phase);

				double attack = Math.min(1.0, i / (SAMPLE_RATE * 0.004));
				double decay = Math.exp(-3.2 * progress);
				double sample = wave * attack * decay * vol * 0.5;

				short s = (short) (Math.max(-1.0, Math.min(1.0, sample)) * Short.MAX_VALUE);
				int idx = (cursor + i) * 2;
				out[idx] = (byte) (s & 0xFF);
				out[idx + 1] = (byte) ((s >> 8) & 0xFF);
			}

			cursor += samples + (int) (SAMPLE_RATE * gapMs / 1000.0);
		}

		return out;
	}
}
