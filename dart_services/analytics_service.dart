import 'package:firebase_analytics/firebase_analytics.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

/// Centralized Analytics service to track user engagement metrics
/// such as video views, likes, shares, and screen transitions.
class FirebaseAnalyticsService {
  final FirebaseAnalytics _analytics = FirebaseAnalytics.instance;

  /// Log when a user views a short video.
  Future<void> logVideoView({
    required String videoId,
    required String title,
    required String creatorId,
  }) async {
    await _analytics.logEvent(
      name: 'video_view',
      parameters: {
        'video_id': videoId,
        'video_title': title,
        'creator_id': creatorId,
        'timestamp': DateTime.now().millisecondsSinceEpoch,
      },
    );
  }

  /// Log when a user likes or un-likes a video.
  Future<void> logVideoLike({
    required String videoId,
    required String creatorId,
    required bool isLiked,
  }) async {
    await _analytics.logEvent(
      name: 'video_like',
      parameters: {
        'video_id': videoId,
        'creator_id': creatorId,
        'is_liked': isLiked ? 1 : 0,
      },
    );
  }

  /// Log when a user shares a video.
  Future<void> logVideoShare({
    required String videoId,
    required String platform,
  }) async {
    await _analytics.logEvent(
      name: 'video_share',
      parameters: {
        'video_id': videoId,
        'share_platform': platform,
      },
    );
  }

  /// Log screen transitions for Feed/Profile views.
  Future<void> logScreenView({required String screenName}) async {
    await _analytics.logScreenView(screenName: screenName);
  }

  /// Log profile views of other content creators.
  Future<void> logProfileView({
    required String viewedUserId,
    required String viewedUsername,
  }) async {
    await _analytics.logEvent(
      name: 'profile_view',
      parameters: {
        'viewed_user_id': viewedUserId,
        'viewed_username': viewedUsername,
      },
    );
  }

  /// Set user properties for customized analytics breakdown.
  Future<void> setUserProperties({
    required String userId,
    required String username,
  }) async {
    await _analytics.setUserId(id: userId);
    await _analytics.setUserProperty(name: 'username', value: username);
  }
}

/// Riverpod provider for the central Firebase Analytics service.
final analyticsServiceProvider = Provider<FirebaseAnalyticsService>((ref) {
  return FirebaseAnalyticsService();
});
