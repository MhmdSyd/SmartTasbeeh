from evaluate import merge, report, score


def ev(i, s, e, speed="normal"):
    return {"id": i, "start": s, "end": e, "speed": speed}


def test_counts_missed_false_duplicate():
    truth = [ev("a", 0, 500), ev("a", 500, 1000, "fast"), ev("b", 1000, 1500)]
    detected = [ev("a", 10, 490), ev("a", 20, 500), ev("b", 3000, 3500)]
    r = score(truth, detected)
    assert (r["matched"], r["missed"], r["duplicate"], r["false"]) == (1, 2, 1, 1)
    assert "By speed" in report(merge([r, r]))


def test_wrong_phrase_is_not_a_match():
    r = score([ev("a", 0, 500)], [ev("b", 0, 500)])
    assert (r["matched"], r["false"]) == (0, 1)
