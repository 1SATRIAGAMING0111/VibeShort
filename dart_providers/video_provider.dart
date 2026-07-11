import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../dart_models/video_model.dart';
import 'repository_interface.dart';
import 'user_provider.dart';

class VideoState {
  final List<VideoModel> videos;
  final bool isLoading;
  final String? errorMessage;

  VideoState({
    this.videos = const [],
    this.isLoading = false,
    this.errorMessage,
  });

  VideoState copyWith({
    List<VideoModel>? videos,
    bool? isLoading,
    String? errorMessage,
  }) {
    return VideoState(
      videos: videos ?? this.videos,
      isLoading: isLoading ?? this.isLoading,
      errorMessage: errorMessage ?? this.errorMessage,
    );
  }
}

class VideoNotifier extends StateNotifier<VideoState> {
  final IVibeRepository _repository;

  VideoNotifier(this._repository) : super(VideoState());

  // Fetch all videos from repository
  Future<void> fetchVideos() async {
    state = state.copyWith(isLoading: true, errorMessage: null);
    try {
      final videos = await _repository.fetchVideos();
      state = state.copyWith(videos: videos, isLoading: false);
    } catch (e) {
      state = state.copyWith(isLoading: false, errorMessage: e.toString());
    }
  }

  // Add a new video
  Future<void> addVideo(VideoModel video) async {
    state = state.copyWith(isLoading: true, errorMessage: null);
    try {
      await _repository.addVideo(video);
      state = state.copyWith(
        videos: [video, ...state.videos],
        isLoading: false,
      );
    } catch (e) {
      state = state.copyWith(isLoading: false, errorMessage: e.toString());
    }
  }

  // Update an existing video
  Future<void> updateVideo(VideoModel video) async {
    state = state.copyWith(isLoading: true, errorMessage: null);
    try {
      await _repository.updateVideo(video);
      state = state.copyWith(
        videos: state.videos.map((v) => v.id == video.id ? video : v).toList(),
        isLoading: false,
      );
    } catch (e) {
      state = state.copyWith(isLoading: false, errorMessage: e.toString());
    }
  }

  // Toggle video like (optimistic update)
  Future<void> toggleLikeVideo(String videoId, String userId) async {
    try {
      // Perform optimistic update in local state
      state = state.copyWith(
        videos: state.videos.map((v) {
          if (v.id == videoId) {
            final isLikedNew = !v.isLiked;
            final likesCountNew = isLikedNew ? v.likesCount + 1 : v.likesCount - 1;
            return v.copyWith(
              isLiked: isLikedNew,
              likesCount: likesCountNew,
            );
          }
          return v;
        }).toList(),
      );

      // Call repository
      await _repository.toggleLikeVideo(videoId, userId);
    } catch (e) {
      state = state.copyWith(errorMessage: 'Gagal menyukai video: ${e.toString()}');
      // Re-fetch to sync with backend in case of failure
      fetchVideos();
    }
  }
}

// Global provider for VideoNotifier
final videoProvider = StateNotifierProvider<VideoNotifier, VideoState>((ref) {
  final repository = ref.watch(repositoryProvider);
  return VideoNotifier(repository);
});
