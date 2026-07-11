class UserModel {
  final String id;
  final String username;
  final String displayName;
  final String bio;
  final String avatarUrl;
  final int followersCount;
  final int followingCount;
  final int totalLikes;
  final bool isFollowing;
  final bool isOnline;
  final bool isTyping;
  final int coins;
  final int earnings;

  UserModel({
    required this.id,
    required this.username,
    required this.displayName,
    required this.bio,
    required this.avatarUrl,
    this.followersCount = 0,
    this.followingCount = 0,
    this.totalLikes = 0,
    this.isFollowing = false,
    this.isOnline = false,
    this.isTyping = false,
    this.coins = 1000,
    this.earnings = 0,
  });

  factory UserModel.fromJson(Map<String, dynamic> json) {
    return UserModel(
      id: json['id'] as String? ?? '',
      username: json['username'] as String? ?? '',
      displayName: json['displayName'] as String? ?? '',
      bio: json['bio'] as String? ?? '',
      avatarUrl: json['avatarUrl'] as String? ?? '',
      followersCount: json['followersCount'] as int? ?? 0,
      followingCount: json['followingCount'] as int? ?? 0,
      totalLikes: json['totalLikes'] as int? ?? 0,
      isFollowing: json['isFollowing'] as bool? ?? false,
      isOnline: json['isOnline'] as bool? ?? false,
      isTyping: json['isTyping'] as bool? ?? false,
      coins: json['coins'] as int? ?? 1000,
      earnings: json['earnings'] as int? ?? 0,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'id': id,
      'username': username,
      'displayName': displayName,
      'bio': bio,
      'avatarUrl': avatarUrl,
      'followersCount': followersCount,
      'followingCount': followingCount,
      'totalLikes': totalLikes,
      'isFollowing': isFollowing,
      'isOnline': isOnline,
      'isTyping': isTyping,
      'coins': coins,
      'earnings': earnings,
    };
  }

  UserModel copyWith({
    String? id,
    String? username,
    String? displayName,
    String? bio,
    String? avatarUrl,
    int? followersCount,
    int? followingCount,
    int? totalLikes,
    bool? isFollowing,
    bool? isOnline,
    bool? isTyping,
    int? coins,
    int? earnings,
  }) {
    return UserModel(
      id: id ?? this.id,
      username: username ?? this.username,
      displayName: displayName ?? this.displayName,
      bio: bio ?? this.bio,
      avatarUrl: avatarUrl ?? this.avatarUrl,
      followersCount: followersCount ?? this.followersCount,
      followingCount: followingCount ?? this.followingCount,
      totalLikes: totalLikes ?? this.totalLikes,
      isFollowing: isFollowing ?? this.isFollowing,
      isOnline: isOnline ?? this.isOnline,
      isTyping: isTyping ?? this.isTyping,
      coins: coins ?? this.coins,
      earnings: earnings ?? this.earnings,
    );
  }
}
