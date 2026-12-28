"""Compatibility fixture responses for native media and shared settings."""
import json
from pathlib import Path
import sys
import tempfile
import unittest
from urllib.error import HTTPError
from urllib.request import Request, urlopen

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from fixture_support import fixture_server


class VideoMetadataFixtureTest(unittest.TestCase):
    def test_live_hls_window_uses_three_fragments_and_reset_restores_vod(self):
        with tempfile.TemporaryDirectory() as media, fixture_server(media) as base:
            playlist = '#EXTM3U\n#EXT-X-MAP:URI="init.m4s"\n' + ''.join(
                f'#EXTINF:4,\n{i}.m4s\n' for i in range(6)) + '#EXT-X-ENDLIST\n'
            Path(media, 'media_0.m3u8').write_text(playlist)
            url = base + '/media/media_0.m3u8'
            with urlopen(Request(base + '/test/recovery', data=b'{"recoveryLive":true}')):
                pass
            with urlopen(url) as response:
                live = response.read().decode()
            self.assertEqual(3, live.count('#EXTINF:'))
            self.assertIn('#EXT-X-MEDIA-SEQUENCE:1', live)
            self.assertNotIn('#EXT-X-ENDLIST', live)
            with urlopen(Request(base + '/test/reset', data=b'{}')):
                pass
            with urlopen(url) as response:
                self.assertEqual(playlist, response.read().decode())

    def test_empty_response_recovers_and_reset_clears_pending_failures(self):
        with tempfile.TemporaryDirectory() as media, fixture_server(media) as base:
            def post(path, data=None):
                with urlopen(Request(base + path, data=json.dumps(data or {}).encode(),
                                     headers={'Content-Type': 'application/json'})) as response:
                    return json.load(response)

            def video():
                return urlopen(base + '/api/v1/videos/testvideo01')

            post('/test/stream', {'type': 'none'})
            with video() as response:
                data = json.load(response)
                self.assertNotIn('dashUrl', data)
                self.assertEqual([], data['adaptiveFormats'])
                self.assertEqual([], data['formatStreams'])
            with urlopen(base + '/api/v1/videos/testvideo01/downloads') as response:
                self.assertFalse(json.load(response)['allowed'])
            post('/test/stream', {'type': 'manifest-denied'})
            with video() as response:
                manifest = json.load(response)['dashUrl']
            with self.assertRaises(HTTPError) as failure:
                urlopen(base + manifest)
            self.assertEqual(403, failure.exception.code)
            failure.exception.close()
            post('/test/stream', {'type': 'dash', 'emptyNext': True})
            with video() as response:
                self.assertEqual(200, response.status)
                self.assertEqual('application/json', response.headers['Content-Type'])
                self.assertEqual(b'', response.read())
            with video() as response:
                self.assertEqual('testvideo01', json.load(response)['videoId'])

            post('/test/stream', {'type': 'dash', 'emptyNext': True})
            post('/test/reset')
            with video() as response:
                self.assertEqual('testvideo01', json.load(response)['videoId'])

            post('/test/stream', {'type': 'dash', 'failNext': True})
            with self.assertRaises(HTTPError) as failure:
                video()
            self.assertEqual(503, failure.exception.code)
            failure.exception.close()
            with video() as response:
                self.assertEqual('testvideo01', json.load(response)['videoId'])

    def test_identity_revision_and_committed_spoiler_failure(self):
        with tempfile.TemporaryDirectory() as media, fixture_server(media) as base:
            def request(path, method='GET', data=None):
                headers = {'Authorization': 'Bearer fixture-token', 'Content-Type': 'application/json'}
                body = json.dumps(data).encode() if data is not None else None
                with urlopen(Request(base + path, data=body, headers=headers, method=method)) as response:
                    return json.load(response)

            identity = '/api/v1/auth/dearrow/identity'
            initial = request(identity)
            self.assertFalse(initial['configured'])
            request(identity, 'PUT', {'privateId': 'a' * 64, 'revision': initial['revision'], 'confirmed': False})
            current = request(identity)
            self.assertTrue(current['configured'])
            for revision, confirmed, status in [(current['revision'], False, 400), (initial['revision'], True, 409)]:
                with self.assertRaises(HTTPError) as failure:
                    request(identity, 'PUT', {'privateId': 'b' * 64, 'revision': revision, 'confirmed': confirmed})
                self.assertEqual(status, failure.exception.code)
                failure.exception.close()
            self.assertEqual(current, request(identity))
            request(identity, 'PUT', {'privateId': 'b' * 64, 'revision': current['revision'], 'confirmed': True})
            self.assertNotEqual(current['revision'], request(identity)['revision'])

            request('/test/sponsorblock', 'POST', {'failSpoilerAfterCommit': True})
            channel = 'UC' + 'a' * 22
            rule = {'hide_title': True, 'hide_thumbnail': False, 'reveal_after_days': None}
            with self.assertRaises(HTTPError) as failure:
                request('/api/v1/auth/preferences', 'PATCH', {'channel_spoiler_settings': {channel: rule}})
            self.assertEqual(503, failure.exception.code)
            failure.exception.close()
            saved = request('/api/v1/auth/preferences')['channel_spoiler_settings'][channel]
            self.assertTrue(saved['hide_title'])
            self.assertEqual(1, len(request('/test/state')['spoilerPatches']))
            request('/test/reset', 'POST', {})
            self.assertFalse(request(identity)['configured'])


if __name__ == '__main__':
    unittest.main()
