class CommentModel {
  final String id;
  final String videoId;
  final String userId;
  final String username;
  final String userAvatarUrl;
  final String text;
  final int likesCount;
  final int timestamp;
  final bool isLiked;
  final String? parentId;

  CommentModel({
    required this.id,
    required this.videoId,
    required this.userId,
    required this.username,
    required this.userAvatarUrl,
    required this.text,
    this.likesCount = 0,
    required this.timestamp,
    this.isLiked = false,
    this.parentId,
  });

  factory CommentModel.fromJson(Map<String, dynamic> json) {
    return CommentModel(
      id: json['id'] as String? ?? '',
      videoId: json['videoId'] as String? ?? '',
      userId: json['userId'] as String? ?? '',
      username: json['username'] as String? ?? '',
      userAvatarUrl: json['userAvatarUrl'] as String? ?? '',
      text: json['text'] as String? ?? '',
      likesCount: json['likesCount'] as int? ?? 0,
      timestamp: json['timestamp'] as int? ?? DateTime.now().millisecondsSinceEpoch,
      isLiked: json['isLiked'] as bool? ?? false,
      parentId: json['parentId'] as String?,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'id': id,
      'videoId': videoId,
      'userId': userId,
      'username': username,
      'userAvatarUrl': userAvatarUrl,
      'text': text,
      'likesCount': likesCount,
      'timestamp': timestamp,
      'isLiked': isLiked,
      'parentId': parentId,
    };
  }

  CommentModel copyWith({
    String? id,
    String? videoId,
    String? userId,
    String? username,
    String? userAvatarUrl,
    String? text,
    int? likesCount,
    int? timestamp,
    bool? isLiked,
    String? parentId,
  }) {
    return CommentModel(
      id: id ?? this.id,
      videoId: videoId ?? this.videoId,
      userId: userId ?? this.userId,
      username: username ?? this.username,
      userAvatarUrl: userAvatarUrl ?? this.userAvatarUrl,
      text: text ?? this.text,
      likesCount: likesCount ?? this.likesCount,
      timestamp: timestamp ?? this.timestamp,
      isLiked: isLiked ?? this.isLiked,
      parentId: parentId ?? this.parentId,
    );
  }
}
