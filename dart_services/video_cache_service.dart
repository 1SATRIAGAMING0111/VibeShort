import 'dart:io';
import 'package:flutter_cache_manager/flutter_cache_manager.dart';

/// Custom cache manager configuration for short video content (similar to TikTok).
/// Configured to optimize video playback performance, prevent buffering,
/// and manage user device bandwidth and storage usage aggressively.
class VideoCacheManager extends CacheManager {
  static const String key = 'vibeShortVideoCache';

  static final VideoCacheManager _instance = VideoCacheManager._internal();

  factory VideoCacheManager() {
    return _instance;
  }

  VideoCacheManager._internal()
      : super(
          Config(
            key,
            stalePeriod: const Duration(days: 7), // Files expire and delete after 7 days of non-usage
            maxNrOfCacheObjects: 100, // Hard limit of 100 video objects to restrict disk space consumption
            repo: JsonCacheInfoRepository(databaseName: key),
            fileService: HttpFileService(),
          ),
        );
}

/// Centralized service to manage video caching, streaming preparation, and offline fallbacks.
class VideoCacheService {
  final VideoCacheManager _cacheManager = VideoCacheManager();

  // Singleton pattern
  static final VideoCacheService _instance = VideoCacheService._internal();
  factory VideoCacheService() => _instance;
  VideoCacheService._internal();

  /// Retrieve cached video file or stream directly if not cached yet.
  /// If it exists in the cache, returns the local file instantly.
  Future<File?> getCachedVideoFile(String url) async {
    try {
      final FileInfo? fileInfo = await _cacheManager.getFileFromCache(url);
      if (fileInfo != null) {
        return fileInfo.file;
      }
    } catch (e) {
      // Fail silently to fallback to network streaming smoothly
    }
    return null;
  }

  /// Downloads and caches the video file on-demand.
  /// Useful during active playback or when cache status check fails.
  Future<File?> downloadAndCacheVideo(String url) async {
    try {
      final File file = await _cacheManager.getSingleFile(url);
      return file;
    } catch (e) {
      // Network or download failure
      return null;
    }
  }

  /// Pre-cache or download the next upcoming video feed in the background.
  /// This optimizes performance and drastically reduces user wait times/buffering during swiping.
  Future<void> preCacheVideo(String url) async {
    try {
      // Download the file into cache without blocking the UI thread
      _cacheManager.downloadFile(url);
    } catch (e) {
      // Pre-caching should never interrupt the main user experience
    }
  }

  /// Batch pre-cache next list of feed videos.
  Future<void> preCacheBatch(List<String> urls) async {
    for (final url in urls) {
      preCacheVideo(url);
    }
  }

  /// Empty the entire cache storage when manually triggered or when device storage runs low.
  Future<void> clearAllVideoCache() async {
    try {
      await _cacheManager.emptyCache();
    } catch (e) {
      // Silent catch
    }
  }
}
