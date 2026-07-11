import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../dart_providers/comment_provider.dart';
import '../dart_providers/auth_provider.dart';
import '../dart_providers/theme_provider.dart';

class CommentsSheet extends ConsumerStatefulWidget {
  final String videoId;

  const CommentsSheet({super.key, required this.videoId});

  /// Static helper to trigger comments sheet modal dynamically
  static void show(BuildContext context, String videoId) {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (context) => FractionallySizedBox(
        heightFactor: 0.75,
        child: CommentsSheet(videoId: videoId),
      ),
    );
  }

  @override
  ConsumerState<CommentsSheet> createState() => _CommentsSheetState();
}

class _CommentsSheetState extends ConsumerState<CommentsSheet> {
  final _commentController = TextEditingController();

  @override
  void initState() {
    super.initState();
    // Fetch comments for the active video
    WidgetsBinding.instance.addPostFrameCallback((_) {
      ref.read(commentProvider.notifier).fetchComments(widget.videoId);
    });
  }

  @override
  void dispose() {
    _commentController.dispose();
    super.dispose();
  }

  void _postComment() {
    if (_commentController.text.trim().isEmpty) return;

    final currentUser = ref.read(authProvider).value;
    if (currentUser == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Anda harus masuk log terlebih dahulu.')),
      );
      return;
    }

    ref.read(commentProvider.notifier).addComment(
          videoId: widget.videoId,
          userId: currentUser.id,
          username: currentUser.username,
          avatarUrl: currentUser.avatarUrl,
          text: _commentController.text.trim(),
        );

    _commentController.clear();
    FocusScope.of(context).unfocus();
  }

  @override
  Widget build(BuildContext context) {
    final commentState = ref.watch(commentProvider);
    final comments = commentState.comments;
    final currentUser = ref.read(authProvider).value;

    return Container(
      decoration: const BoxDecoration(
        color: AppTheme.darkSurface,
        borderRadius: BorderRadius.only(
          topLeft: Radius.circular(24),
          topRight: Radius.circular(24),
        ),
      ),
      child: Column(
        children: [
          // Drag handle aesthetic indicator
          const SizedBox(height: 12),
          Container(
            width: 40,
            height: 4,
            decoration: BoxDecoration(
              color: Colors.white24,
              borderRadius: BorderRadius.circular(2),
            ),
          ),
          const SizedBox(height: 16),

          // Header count
          Text(
            '${comments.length} Komentar',
            style: const TextStyle(
              fontSize: 16,
              fontWeight: FontWeight.bold,
              color: Colors.white,
            ),
          ),
          const Divider(color: Colors.white12, height: 24),

          // Comments List
          Expanded(
            child: commentState.isLoading
                ? const Center(child: CircularProgressIndicator(color: AppTheme.darkPrimary))
                : comments.isEmpty
                    ? const Center(
                        child: Text(
                          'Jadilah yang pertama mengomentari video ini! 💬',
                          style: TextStyle(color: AppTheme.darkTextSecondary),
                        ),
                      )
                    : ListView.builder(
                        padding: const EdgeInsets.symmetric(horizontal: 16),
                        itemCount: comments.length,
                        itemBuilder: (context, index) {
                          final comment = comments[index];
                          final isMyComment = currentUser != null && comment.userId == currentUser.id;

                          return Padding(
                            padding: const EdgeInsets.only(bottom: 16),
                            child: Row(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                CircleAvatar(
                                  radius: 18,
                                  backgroundImage: NetworkImage(comment.avatarUrl),
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        '@${comment.username}',
                                        style: const TextStyle(
                                          fontWeight: FontWeight.bold,
                                          color: AppTheme.darkSecondary,
                                          fontSize: 13,
                                        ),
                                      ),
                                      const SizedBox(height: 4),
                                      Text(
                                        comment.text,
                                        style: const TextStyle(color: Colors.white, fontSize: 14),
                                      ),
                                      const SizedBox(height: 4),
                                      Text(
                                        comment.createdAt,
                                        style: const TextStyle(color: Colors.white24, fontSize: 10),
                                      ),
                                    ],
                                  ),
                                ),
                                // Like Comment & Delete Actions
                                Column(
                                  children: [
                                    IconButton(
                                      icon: Icon(
                                        comment.isLiked ? Icons.favorite_rounded : Icons.favorite_border_rounded,
                                        size: 16,
                                        color: comment.isLiked ? AppTheme.darkPrimary : Colors.white38,
                                      ),
                                      onPressed: () {
                                        ref.read(commentProvider.notifier).toggleLikeComment(comment.id);
                                      },
                                    ),
                                    Text(
                                      comment.likesCount.toString(),
                                      style: const TextStyle(color: Colors.white38, fontSize: 10),
                                    ),
                                    if (isMyComment)
                                      IconButton(
                                        icon: const Icon(Icons.delete_outline_rounded, size: 16, color: Colors.redAccent),
                                        onPressed: () {
                                          ref.read(commentProvider.notifier).deleteComment(comment.id);
                                        },
                                      ),
                                  ],
                                ),
                              ],
                            ),
                          );
                        },
                      ),
          ),

          // Bottom Input Field
          Padding(
            padding: EdgeInsets.only(
              left: 16,
              right: 16,
              bottom: MediaQuery.of(context).viewInsets.bottom + 16,
              top: 8,
            ),
            child: Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _commentController,
                    style: const TextStyle(color: Colors.white),
                    decoration: InputDecoration(
                      hintText: 'Tambahkan komentar...',
                      hintStyle: const TextStyle(color: AppTheme.darkTextSecondary),
                      filled: true,
                      fillColor: AppTheme.darkBackground,
                      contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
                      border: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(30),
                        borderSide: BorderSide.none,
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                IconButton(
                  icon: const Icon(Icons.send_rounded, color: AppTheme.darkPrimary),
                  onPressed: _postComment,
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
