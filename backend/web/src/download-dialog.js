export const APK_DOWNLOAD_PATH = '/api/download/ai-sheet-music.apk';

const transitions = {
  closed: { open: 'options' },
  options: { scan: 'qr', close: 'closed' },
  qr: { back: 'options', close: 'closed' },
};

export function nextDownloadDialogState(current, action) {
  return transitions[current]?.[action] ?? current;
}
