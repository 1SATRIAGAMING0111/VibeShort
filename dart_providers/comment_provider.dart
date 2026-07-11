import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../dart_models/comment_model.dart';
import 'repository_interface.dart';
import 'user_provider.dart';

class CommentState {
  final Map<String, List<CommentModel>> commentsByVideoId; // Group comments by video ID
  final bool isLoading;
  final String? errorMessage;

  CommentState({
    this.commentsByVideoId = const {},
    this.isLoading = false,
    this.errorMessage,
  });

  CommentState copyWith({
    Map<String, List<CommentModel>>? commentsByVideoId,
    bool? isLoading,
    String? errorMessage,
  }) {
    return CommentState(
      commentsByVideoId: commentsByVideoId ?? this.commentsByVideoId,
      isLoading: isLoading ?? this.isLoading,
      errorMessage: errorMessage ?? this.errorMessage,
    );
  }
}

class CommentNotifier extends StateNotifier<CommentState> {
  final IVibeRepository _repository;

  CommentNotifier(this._repository) : super(CommentState());

  // Fetch comments for a specific video
  Future<void> fetchComments(String videoId) async {
    state = state.copyWith(isLoading: true, errorMessage: null);
    try {
      final comments = await _repository.fetchComments(videoId);
      
      final updatedMap = Map<String, List<CommentModel>>.from(state.commentsByVideoId);
      updatedMap[videoId] = comments;

      state = state.copyWith(
        commentsByVideoId: updatedMap,
        isLoading: false,
      );
    } catch (e) {
      state = state.copyWith(isLoading: false, errorMessage: e.toString());
    }
  }

  // Add a new comment to a video
  Future<void> addComment(CommentModel comment) async {
    state = state.copyWith(isLoading: true, errorMessage: null);
    try {
      await _repository.addComment(comment);
      
      final videoId = comment.videoId;
      final currentComments = state.commentsByVideoId[videoId] ?? [];
      final updatedComments = [comment, ...currentComments];

      final updatedMap = Map<String, List<CommentModel>>.from(state.commentsByVideoId);
      updatedMap[videoId] = updatedComments;

      state = state.copyWith(
        commentsByVideoId: updatedMap,
        isLoading: false,
      );
    } catch (e) {
      state = state.copyWith(isLoading: false, errorMessage: e.toString());
    }
  }

  // Toggle comment like (optimistic update)
  Future<void> toggleLikeComment(String commentId, String videoId, String userId) async {
    final currentComments = state.commentsByVideoId[videoId] ?? [];
    if (currentComments.isEmpty) return;

    try {
      // Optimistic update
      final updatedComments = currentComments.map((c) {
        if (c.id == commentId) {
          final isLikedNew = !c.isLiked;
          final likesCountNew = isLikedNew ? c.likesCount + 1 : c.likesCount - 1;
          return c.copyWith(
            isLiked: isLikedNew,
            likesCount: likesCountNew,
          );
        }
        return c;
      }).toList();

      final updatedMap = Map<String, List<CommentModel>>.from(state.commentsByVideoId);
      updatedMap[videoId] = updatedComments;

      state = state.copyWith(commentsByVideoId: updatedMap);

      // Call repository
      await _repository.toggleLikeComment(commentId, userId);
    } catch (e) {
      state = state.copyWith(errorMessage: 'Gagal menyukai komentar: ${e.toString()}');
      // Re-fetch comments to restore correct state
      fetchComments(videoId);
    }
  }
}

// Global provider for CommentNotifier
final commentProvider = StateNotifierProvider<CommentNotifier, CommentState>((ref) {
  final repository = ref.watch(repositoryProvider);
  return CommentNotifier(repository);
});
