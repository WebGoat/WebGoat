// @ts-check
/**
 * Texts of a track. A built-in track has label keys; a track imported from a
 * file has the texts its file gave, which are never looked up as labels.
 */

import { t } from '../core/i18n.js';

/** @typedef {import('../core/api.js').TrackDto} TrackDto */

/** @param {TrackDto} track */
export function trackTitle(track) {
  return track.imported ? track.title : t(track.title);
}

/** @param {TrackDto} track */
export function trackDescription(track) {
  if (track.imported) return track.description ?? '';
  return track.description ? t(track.description) : '';
}

/** @param {TrackDto} track */
export function trackDetail(track) {
  if (track.imported) return t('path.imported.detail');
  return track.detail ? t(track.detail) : '';
}

/** @param {TrackDto} track */
export function trackLevel(track) {
  return track.level ? t(track.level) : t('path.imported.level');
}
