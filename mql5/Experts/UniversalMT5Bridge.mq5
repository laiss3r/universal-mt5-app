//+------------------------------------------------------------------+
//|                                         UniversalMT5Bridge.mq5   |
//|                          Universal MT5 - Optional EA Bridge      |
//+------------------------------------------------------------------+
#property copyright "Universal MT5 (Open Source / Free)"
#property version   "1.00"
#property description "Optional terminal-side bridge for Universal MT5 Companion."
#property description "Requires adding Companion URL to MT5 Tools -> Options -> Expert Advisors -> Allow WebRequest."
#property strict

#include <UniversalMT5Protocol.mqh>

input string InpCompanionUrl = "http://127.0.0.1:8765/api/v1/health";
input int    InpPollSeconds  = 10;

int OnInit()
{
   EventSetTimer(MathMax(InpPollSeconds, 5));
   Print("UniversalMT5Bridge initialized. Target URL: ", InpCompanionUrl);
   return(INIT_SUCCEEDED);
}

void OnDeinit(const int reason)
{
   EventKillTimer();
   Print("UniversalMT5Bridge stopped. Reason: ", reason);
}

void OnTimer()
{
   long login = AccountInfoInteger(ACCOUNT_LOGIN);
   string server = AccountInfoString(ACCOUNT_SERVER);
   double balance = AccountInfoDouble(ACCOUNT_BALANCE);
   double equity = AccountInfoDouble(ACCOUNT_EQUITY);

   string payload = UMT5_BuildHealthJson(login, server, balance, equity);
   char post[];
   char result[];
   string headers = "Content-Type: application/json\r\n";
   string resultHeaders;

   int res = WebRequest("GET", InpCompanionUrl, headers, 3000, post, result, resultHeaders);
   if(res == -1)
   {
      int err = GetLastError();
      Print("UniversalMT5Bridge WebRequest failed. Error=", err,
            " (Ensure URL is allowed in MT5 Options -> Expert Advisors)");
   }
   else
   {
      Print("UniversalMT5Bridge heartbeat OK. HTTP=", res, " Payload=", payload);
   }
}
