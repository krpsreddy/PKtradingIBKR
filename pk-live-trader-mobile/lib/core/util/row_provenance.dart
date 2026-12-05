import '../../models/quote.dart';
import '../../models/ranked_opportunity.dart';
import '../../models/scanner_snapshot.dart';
import 'price_provenance.dart';

ProvenanceView provenanceForOpportunity({
  required RankedOpportunity opp,
  ScannerSnapshot? scanner,
  SymbolQuote? quote,
  DateTime? now,
}) {
  var facts = opp.facts.overlay(scanner?.bySymbol(opp.symbol)?.facts);
  if (scanner?.explicitHistorical == true) {
    facts = facts.markHistorical();
  }
  final price = quote?.price;
  return resolveOpportunityProvenance(
    facts: facts,
    quoteTimestampSeconds: quote?.timestamp,
    quoteStale: quote?.stale ?? false,
    quotePriceMissing: price == null || price <= 0,
    scannerReceived: scanner != null,
    scannerGeneratedAtMs: scanner?.generatedAt,
    scannerHasGeneratedAt: scanner?.hasGeneratedAt ?? false,
    now: now,
  );
}
