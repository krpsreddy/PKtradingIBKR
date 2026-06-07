import 'package:flutter_riverpod/flutter_riverpod.dart';

/// Active bottom-nav index — used so background tabs (IndexedStack) do not prefetch APIs.
final shellTabIndexProvider = StateProvider<int>((ref) => 0);
