import '../dart_models/user_model.dart';
import '../dart_models/video_model.dart';
import '../dart_models/comment_model.dart';

abstract class IVibeRepository {
  Future<UserModel> fetchUser(String id);
  Future<List<UserModel>> fetchUsers();
  Future<void> updateUser(UserModel user);
  Future<void> toggleFollow(String currentUserId, String targetUserId);

  Future<List<VideoModel>> fetchVideos();
  Future<void> addVideo(VideoModel video);
  Future<void> updateVideo(VideoModel video);
  Future<void> toggleLikeVideo(String videoId, String userId);

  Future<List<CommentModel>> fetchComments(String videoId);
  Future<void> addComment(CommentModel comment);
  Future<void> toggleLikeComment(String commentId, String userId);
}
