import 'package:flutter/widgets.dart';

/// Space after the last row. The shell nav sits outside the body, so this
/// is a short gap plus any inset the scaffold did not already consume.
const double kListEndGap = 24;

EdgeInsets screenListPadding(
  BuildContext context, {
  double top = 12,
  double left = 12,
  double right = 12,
}) {
  final safe = MediaQuery.paddingOf(context).bottom;
  return EdgeInsets.fromLTRB(left, top, right, kListEndGap + safe);
}
