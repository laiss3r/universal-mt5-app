//+------------------------------------------------------------------+
//|                                       UniversalMT5Protocol.mqh   |
//|                          Universal MT5 - Optional EA Bridge      |
//+------------------------------------------------------------------+
#property copyright "Universal MT5 (Open Source / Free)"
#property strict

string UMT5_BuildHealthJson(long login, string server, double balance, double equity)
{
   return StringFormat(
      "{\"source\":\"mql5_ea\",\"login\":%I64d,\"server\":\"%s\",\"balance\":%.2f,\"equity\":%.2f,\"terminal_connected\":%s}",
      login,
      server,
      balance,
      equity,
      (TerminalInfoInteger(TERMINAL_CONNECTED) != 0) ? "true" : "false"
   );
}
