class VideoModel {
  final String id;
  final String userId;
  final String username;
  final String userAvatarUrl;
  final String title;
  final String musicTitle;
  final String videoUrl;
  final String thumbnailUrl;
  final int likesCount;
  final int commentsCount;
  final int sharesCount;
  final bool isLiked;
  final bool isSaved;
  final String hashtags;
  final int timestamp;

  VideoModel({
    required this.id,
    required this.userId,
    required this.username,
    required this.userAvatarUrl,
    required this.title,
    required this.musicTitle,
    required this.videoUrl,
    required this.thumbnailUrl,
    this.likesCount = 0,
    this.commentsCount = 0,
    this.sharesCount = 0,
    this.isLiked = false,
    this.isSaved = false,
    required this.hashtags,
    required this.timestamp,
  });

  factory VideoModel.fromJson(Map<String, dynamic> json) {
    return VideoModel(
      id: json['id'] as String? ?? '',
      userId: json['userId'] as String? ?? '',
      username: json['username'] as String? ?? '',
      userAvatarUrl: json['userAvatarUrl'] as String? ?? '',
      title: json['title'] as String? ?? '',
      musicTitle: json['musicTitle'] as String? ?? '',
      videoUrl: json['videoUrl'] as String? ?? '',
      thumbnailUrl: json['thumbnailUrl'] as String? ?? '',
      likesCount: json['likesCount'] as int? ?? 0,
      commentsCount: json['commentsCount'] as int? ?? 0,
      sharesCount: json['sharesCount'] as int? ?? 0,
      isLiked: json['isLiked'] as bool? ?? false,
      isSaved: json['isSaved'] as bool? ?? false,
      hashtags: json['hashtags'] as String? ?? '',
      timestamp: json['timestamp'] as int? ?? DateTime.now().millisecondsSinceEpoch,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'id': id,
      'userId': userId,
      'username': username,
      'userAvatarUrl': userAvatarUrl,
      'title': title,
      'musicTitle': musicTitle,
      'videoUrl': videoUrl,
      'thumbnailUrl': thumbnailUrl,
      'likesCount': likesCount,
      'commentsCount': commentsCount,
      'sharesCount': sharesCount,
      'isLiked': isLiked,
      'isSaved': isSaved,
      'hashtags': hashtags,
      'timestamp': timestamp,
    };
  }

  VideoModel copyWith({
    String? id,
    String? userId,
    String? username,
    String? userAvatarUrl,
    String? title,
    String? musicTitle,
    String? videoUrl,
    String? thumbnailUrl,
    int? likesCount,
    int? commentsCount,
    int? sharesCount,
    bool? isLiked,
    bool? isSaved,
    String? hashtags,
    int? timestamp,
  }) {
    return VideoModel(
      id: id ?? this.id,
      userId: userId ?? this.userId,
      username: username ?? this.username,
      userAvatarUrl: userAvatarUrl ?? this.userAvatarUrl,
      title: title ?? this.title,
      musicTitle: musicTitle ?? this.musicTitle,
      videoUrl: videoUrl ?? this.videoUrl,
      thumbnailUrl: thumbnailUrl ?? this.thumbnailUrl,
      likesCount: likesCount ?? this.likesCount,
      commentsCount: commentsCount ?? this.commentsCount,
      sharesCount: sharesCount ?? this.sharesCount,
      isLiked: isLiked ?? this.isLiked,
      isSaved: isSaved ?? this.isSaved,
      hashtags: hashtags ?? this.hashtags,
      timestamp: timestamp ?? this.timestamp,
    );
  }
}
