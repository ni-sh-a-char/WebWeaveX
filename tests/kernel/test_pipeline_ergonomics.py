import webweavex as wwx
from webweavex import UniversalInput, run_canonical_pipeline


def test_pipeline_result_dict_and_attribute_ergonomics():
    inp = UniversalInput(
        source="hello runtime",
        sourceType="text",
        session={"auth_token": "authorized_user_session"},
        previous_session="prev_tok",
    )
    assert inp.source_type == "text"
    assert inp.previous_session == "prev_tok"

    res = run_canonical_pipeline(inp)
    assert isinstance(res, dict)
    assert res["pipeline_hash"] == res.pipeline_hash
    assert len(res.pipeline_hash) == 64
    assert isinstance(res.graph.nodes, list)
    assert isinstance(res.graph.edges, list)
    assert res.encrypted_session.startswith("kaalka-gcm-v1:")
    assert len(res.fingerprint.dom_hash) == 64
    assert wwx.__version__ == "3.1.0"
