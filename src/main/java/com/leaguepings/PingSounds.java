package com.leaguepings;

import java.io.ByteArrayInputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.audio.AudioPlayer;

/**
 * Short synthesized chimes, one per ping type, in the spirit of League's ping
 * sounds. Rendered to an in-memory WAV on first use (so the repo ships no
 * audio assets) and played through the client's AudioPlayer.
 */
@Slf4j
@Singleton
class PingSounds
{
	private static final int SAMPLE_RATE = 44100;

	private final AudioPlayer audioPlayer;
	private final ScheduledExecutorService executor;
	private final Map<PingType, byte[]> wavCache = new ConcurrentHashMap<>();

	@Inject
	PingSounds(AudioPlayer audioPlayer, ScheduledExecutorService executor)
	{
		this.audioPlayer = audioPlayer;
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
			byte[] wav = wavCache.computeIfAbsent(type, PingSounds::renderWav);
			// 100% -> 0 dB; lower volumes attenuate on a log scale
			float gainDb = (float) (20.0 * Math.log10(Math.max(0.02, volumePercent / 100.0)));
			audioPlayer.play(new ByteArrayInputStream(wav), gainDb);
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

	private static byte[] renderWav(PingType type)
	{
		return wrapWav(renderPcm(type));
	}

	private static byte[] renderPcm(PingType type)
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

	/**
	 * Wraps raw 16-bit mono PCM in a canonical 44-byte RIFF/WAVE header so
	 * AudioPlayer can identify the format.
	 */
	private static byte[] wrapWav(byte[] pcm)
	{
		byte[] wav = new byte[44 + pcm.length];
		writeAscii(wav, 0, "RIFF");
		writeIntLE(wav, 4, 36 + pcm.length);
		writeAscii(wav, 8, "WAVE");
		writeAscii(wav, 12, "fmt ");
		writeIntLE(wav, 16, 16); // fmt chunk size
		writeShortLE(wav, 20, 1); // PCM
		writeShortLE(wav, 22, 1); // mono
		writeIntLE(wav, 24, SAMPLE_RATE);
		writeIntLE(wav, 28, SAMPLE_RATE * 2); // byte rate
		writeShortLE(wav, 32, 2); // block align
		writeShortLE(wav, 34, 16); // bits per sample
		writeAscii(wav, 36, "data");
		writeIntLE(wav, 40, pcm.length);
		System.arraycopy(pcm, 0, wav, 44, pcm.length);
		return wav;
	}

	private static void writeAscii(byte[] buf, int offset, String text)
	{
		for (int i = 0; i < text.length(); i++)
		{
			buf[offset + i] = (byte) text.charAt(i);
		}
	}

	private static void writeIntLE(byte[] buf, int offset, int value)
	{
		buf[offset] = (byte) (value & 0xFF);
		buf[offset + 1] = (byte) ((value >> 8) & 0xFF);
		buf[offset + 2] = (byte) ((value >> 16) & 0xFF);
		buf[offset + 3] = (byte) ((value >> 24) & 0xFF);
	}

	private static void writeShortLE(byte[] buf, int offset, int value)
	{
		buf[offset] = (byte) (value & 0xFF);
		buf[offset + 1] = (byte) ((value >> 8) & 0xFF);
	}
}
