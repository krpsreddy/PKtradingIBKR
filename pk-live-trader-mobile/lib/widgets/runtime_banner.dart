import 'package:flutter/material.dart';

import '../core/config/runtime_profile_state.dart';

class RuntimeBanner extends StatelessWidget {
  const RuntimeBanner({super.key});

  @override
  Widget build(BuildContext context) {
    const bg = Color(0xFF1A3A5C);
    const border = Color(0xFFE67E22);

    return Padding(
      padding: const EdgeInsets.fromLTRB(12, 8, 12, 0),
      child: Material(
        color: bg,
        borderRadius: BorderRadius.circular(8),
        child: Container(
          width: double.infinity,
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(8),
            border: Border.all(color: border, width: 1.2),
          ),
          child: const Text(
            RuntimeProfileState.bannerTitle,
            textAlign: TextAlign.center,
            style: TextStyle(
              fontSize: 11,
              fontWeight: FontWeight.w700,
              letterSpacing: 0.4,
              color: Color(0xFFFFD59A),
            ),
          ),
        ),
      ),
    );
  }
}
