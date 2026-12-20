from validation.repeats import cycles, duplicates


def test_duplicates_sorted_once() -> None:
    assert duplicates(["b", "a", "b", "c", "a", "b"]) == ["a", "b"]


def test_no_cycles_in_diamond() -> None:
    assert cycles({"a": {"b", "c"}, "b": {"d"}, "c": {"d"}}) == []


def test_cycle_found_once_from_smallest() -> None:
    assert cycles({"c": {"a"}, "a": {"b"}, "b": {"c"}}) == [["a", "b", "c", "a"]]


def test_reference_to_itself() -> None:
    assert cycles({"a": {"a"}}) == [["a", "a"]]
