import click_track as ct


def page(*meters, tempo='', bpm=None):
    return {'velocity': tempo, 'bpm': bpm, 'beat': {1: dict(enumerate(meters, 1))}}


def test_meter_and_tempo_carry_over_to_the_next_page():
    track = ct.build([page('3-4', '', bpm=132, tempo='andante'), page('', '6-8')])
    assert [(p['page'], p['first'], p['last'], p['beat'], p['note'], p['bpm']) for p in track] == [
        (1, 1, 2, 3, 4, 132), (2, 3, 3, 3, 4, 132), (2, 4, 4, 6, 8, 132)]


def test_defaults_and_tempo_words():
    assert ct.build([page('')])[0] == dict(page=1, first=1, last=1, beat=4, note=4, bpm=60)
    assert ct.build([page('', tempo='allegro')])[0]['bpm'] == 110
    assert ct.build([page('', tempo='allegro', bpm=120)], bpm=50)[0]['bpm'] == 50
    # A new tempo word replaces an older metronome mark.
    assert [p['bpm'] for p in ct.build([page('', bpm=200), page('', tempo='lento')])] == [200, 41]


def test_a_multi_measure_rest_is_several_measures():
    score = dict(page('4-4', '', '3-4'), rests={1: {2: 8}})
    track = ct.build([score])
    assert [(p['first'], p['last'], p['beat']) for p in track] == [(1, 9, 4), (10, 10, 3)]
    assert len(ct.schedule(track)[0]) == 9 * 4 + 3


def test_more_than_nine_lines_and_measures_stay_in_order():
    beat = {line: {m: '' for m in range(1, 13)} for line in range(1, 12)}
    beat[10][11] = '2-4'
    track = ct.build([{'velocity': '', 'bpm': None, 'beat': beat}])
    assert [(p['first'], p['last']) for p in track] == [(1, 118), (119, 132)]


def test_bpm_counts_the_beat_of_the_first_time_signature():
    clicks, length = ct.schedule(ct.build([page('3-4', '6-8', bpm=120)]))
    assert [t for t, _ in clicks] == [0, .5, 1, 1.5, 1.75, 2, 2.25, 2.5, 2.75]
    assert [i for i, (_, first) in enumerate(clicks) if first] == [0, 3]
    assert length == 3


def test_every_click_is_in_the_audio_where_it_belongs():
    track = ct.build([page(*[''] * 100, bpm=137)])
    audio = ct.render(track, 600)
    clicks, _ = ct.schedule(track)
    assert len(clicks) == 400
    for time, _ in clicks:
        at = round(time * ct.SAMPLE_RATE)
        assert not audio[max(0, at - 200):at].any() and audio[at + 1:at + 20].any()


def test_long_audio_is_cut():
    assert len(ct.render(ct.build([page(*[''] * 1000)]), 5)) == 5 * ct.SAMPLE_RATE + 1
