"""Unit tests for the Quick Paste credential parser."""

from app.models import AccountType
from app.parser import parse_credentials


def test_parse_standard_kv_demo():
    raw = """
    Broker: Exness
    Login: 12345678
    Password: MyStrongPassword!9
    Server: Exness-MT5Trial7
    """
    res = parse_credentials(raw)
    assert res.broker == "Exness"
    assert res.login == 12345678
    assert res.password == "MyStrongPassword!9"
    assert res.password_present is True
    assert res.server == "Exness-MT5Trial7"
    assert res.account_type == AccountType.DEMO
    assert res.warnings == []


def test_parse_infers_broker_and_live_type():
    raw = "Account ID: 98765432 | Pwd: secretValue | Server: ICMarketsSC-Live01"
    res = parse_credentials(raw)
    assert res.login == 98765432
    assert res.server == "ICMarketsSC-Live01"
    assert res.broker == "IC Markets"
    assert res.account_type == AccountType.LIVE


def test_parse_missing_fields_reports_warnings():
    res = parse_credentials("Just some random text with no credentials")
    assert res.login is None
    assert res.server is None
    assert res.password_present is False
    assert len(res.warnings) == 3
