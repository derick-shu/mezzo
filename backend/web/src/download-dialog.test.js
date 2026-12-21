import { describe, expect, it } from 'vitest';
import { APK_DOWNLOAD_PATH, nextDownloadDialogState } from './download-dialog.js';

describe('Android app download dialog', () => {
  it('offers the stable English APK download route', () => {
    expect(APK_DOWNLOAD_PATH).toBe('/api/download/ai-sheet-music.apk');
  });

  it('moves between download choices and QR scan view', () => {
    expect(nextDownloadDialogState('closed', 'open')).toBe('options');
    expect(nextDownloadDialogState('options', 'scan')).toBe('qr');
    expect(nextDownloadDialogState('qr', 'back')).toBe('options');
    expect(nextDownloadDialogState('options', 'close')).toBe('closed');
  });
});
