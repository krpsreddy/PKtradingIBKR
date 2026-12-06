import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:pk_live_trader_mobile/core/util/list_padding.dart';

void main() {
  testWidgets('the last row stays above the bottom navigation bar', (tester) async {
    await tester.pumpWidget(
      MaterialApp(
        home: MediaQuery(
          data: const MediaQueryData(padding: EdgeInsets.only(bottom: 34)),
          child: Scaffold(
            body: Builder(
              builder: (context) => ListView(
                padding: screenListPadding(context),
                children: [
                  for (var i = 0; i < 40; i++)
                    SizedBox(key: ValueKey('row$i'), height: 48, child: Text('row $i')),
                ],
              ),
            ),
            bottomNavigationBar: NavigationBar(
              height: 60,
              selectedIndex: 0,
              onDestinationSelected: (_) {},
              destinations: const [
                NavigationDestination(icon: Icon(Icons.home), label: 'Intraday'),
                NavigationDestination(icon: Icon(Icons.show_chart), label: 'Swing'),
              ],
            ),
          ),
        ),
      ),
    );

    await tester.scrollUntilVisible(find.text('row 39'), 300);
    await tester.pumpAndSettle();
    final row = tester.getRect(find.byKey(const ValueKey<String>('row39')));
    final nav = tester.getRect(find.byType(NavigationBar));
    expect(row.bottom, lessThanOrEqualTo(nav.top));
    expect(nav.top - row.bottom, lessThan(80));
  });
}
