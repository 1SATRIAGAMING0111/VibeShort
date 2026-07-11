import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../dart_providers/video_provider.dart';
import '../dart_providers/theme_provider.dart';

class TrendingScreen extends ConsumerStatefulWidget {
  const TrendingScreen({super.key});

  @override
  ConsumerState<TrendingScreen> createState() => _TrendingScreenState();
}

class _TrendingScreenState extends ConsumerState<TrendingScreen> {
  final _searchController = TextEditingController();

  @override
  void dispose() {
    _searchController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final videoState = ref.watch(videoProvider);
    final trendingVideos = videoState.videos.toList();

    // Sort videos by popularity metrics for simple trending score calculation
    trendingVideos.sort((a, b) {
      final scoreA = a.likesCount + (a.commentsCount * 2) + (a.sharesCount * 3);
      final scoreB = b.likesCount + (b.commentsCount * 2) + (b.sharesCount * 3);
      return scoreB.compareTo(scoreA); // Descending order
    });

    final trendingHashtags = [
      {'tag': '#VibePositive', 'posts': '25.4K posts', 'icon': Icons.trending_up_rounded},
      {'tag': '#ShortVideoInspirasi', 'posts': '18.9K posts', 'icon': Icons.flash_on_rounded},
      {'tag': '#TikTokStyleDance', 'posts': '12.5K posts', 'icon': Icons.music_note_rounded},
      {'tag': '#KulinerHitsIndo', 'posts': '9.1K posts', 'icon': Icons.restaurant_menu_rounded},
      {'tag': '#GamingVibes', 'posts': '8.3K posts', 'icon': Icons.gamepad_rounded},
    ];

    return Scaffold(
      backgroundColor: AppTheme.darkBackground,
      appBar: AppBar(
        title: const Text('Temukan Vibe Populer'),
        centerTitle: true,
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            // Search Box Input
            TextField(
              controller: _searchController,
              style: const TextStyle(color: Colors.white),
              decoration: InputDecoration(
                hintText: 'Cari kreator, video, atau hashtag...',
                hintStyle: const TextStyle(color: AppTheme.darkTextSecondary),
                prefixIcon: const Icon(Icons.search_rounded, color: AppTheme.darkPrimary),
                suffixIcon: IconButton(
                  icon: const Icon(Icons.clear_rounded, color: AppTheme.darkTextSecondary),
                  onPressed: () => _searchController.clear(),
                ),
                filled: true,
                fillColor: AppTheme.darkSurface,
                border: OutlineInputBorder(borderRadius: BorderRadius.circular(16), borderSide: BorderSide.none),
              ),
              onSubmitted: (query) {
                if (query.trim().isNotEmpty) {
                  ScaffoldMessenger.of(context).showSnackBar(
                    SnackBar(content: Text('Pencarian untuk: "$query"')),
                  );
                }
              },
            ),
            const SizedBox(height: 32),

            // Banner Hero Carousel placeholder
            Container(
              height: 150,
              decoration: BoxDecoration(
                gradient: const LinearGradient(
                  colors: [AppTheme.darkPrimary, AppTheme.darkAccent],
                  begin: Alignment.topLeft,
                  end: Alignment.bottomRight,
                ),
                borderRadius: BorderRadius.circular(24),
              ),
              child: Stack(
                children: [
                  Positioned(
                    right: -20,
                    bottom: -20,
                    child: Icon(
                      Icons.star_rounded,
                      size: 160,
                      color: Colors.white.withOpacity(0.1),
                    ),
                  ),
                  const Padding(
                    padding: EdgeInsets.all(24),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        Text(
                          '#VibeChallenge2026',
                          style: TextStyle(fontSize: 22, fontWeight: FontWeight.bold, color: Colors.white),
                        ),
                        SizedBox(height: 8),
                        Text(
                          'Bagikan kreativitasmu, kumpulkan koin, dan menangkan total reward senilai jutaan rupiah!',
                          style: TextStyle(fontSize: 12, color: Colors.white80),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 32),

            // Trending Hashtags List Section
            const Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(
                  'Hashtag Populer',
                  style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Colors.white),
                ),
                Icon(Icons.chevron_right_rounded, color: AppTheme.darkSecondary),
              ],
            ),
            const SizedBox(height: 16),
            ListView.builder(
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              itemCount: trendingHashtags.length,
              itemBuilder: (context, index) {
                final hashtag = trendingHashtags[index];
                return ListTile(
                  contentPadding: EdgeInsets.zero,
                  leading: Container(
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(
                      color: AppTheme.darkSurface,
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child: Icon(hashtag['icon'] as IconData, color: AppTheme.darkPrimary),
                  ),
                  title: Text(hashtag['tag'] as String, style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
                  subtitle: Text(hashtag['posts'] as String, style: const TextStyle(color: AppTheme.darkTextSecondary, fontSize: 12)),
                  trailing: const Icon(Icons.keyboard_arrow_right_rounded, color: Colors.white30),
                  onTap: () {
                    ScaffoldMessenger.of(context).showSnackBar(
                      SnackBar(content: Text('Filter berdasarkan hashtag ${hashtag['tag']}')),
                    );
                  },
                );
              },
            ),
            const SizedBox(height: 32),

            // Top Trending Videos Grid Row/Grid
            const Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(
                  'Video Terpopuler',
                  style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: Colors.white),
                ),
                Icon(Icons.local_fire_department_rounded, color: Colors.orange),
              ],
            ),
            const SizedBox(height: 16),
            trendingVideos.isEmpty
                ? const Center(child: Text('Tidak ada video trending saat ini.'))
                : GridView.builder(
                    shrinkWrap: true,
                    physics: const NeverScrollableScrollPhysics(),
                    gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
                      crossAxisCount: 2,
                      childAspectRatio: 3 / 4,
                      crossAxisSpacing: 12,
                      mainAxisSpacing: 12,
                    ),
                    itemCount: trendingVideos.length > 4 ? 4 : trendingVideos.length,
                    itemBuilder: (context, index) {
                      final video = trendingVideos[index];
                      return ClipRRect(
                        borderRadius: BorderRadius.circular(16),
                        child: Stack(
                          fit: StackFit.expand,
                          children: [
                            Image.network(video.thumbnailUrl, fit: BoxFit.cover),
                            Container(
                              decoration: const BoxDecoration(
                                gradient: LinearGradient(
                                  begin: Alignment.topCenter,
                                  end: Alignment.bottomCenter,
                                  colors: [Colors.transparent, Colors.black87],
                                ),
                              ),
                            ),
                            Positioned(
                              left: 12,
                              bottom: 12,
                              right: 12,
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    video.title,
                                    maxLines: 1,
                                    overflow: TextOverflow.ellipsis,
                                    style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 12),
                                  ),
                                  const SizedBox(height: 4),
                                  Row(
                                    children: [
                                      const Icon(Icons.favorite, color: AppTheme.darkPrimary, size: 14),
                                      const SizedBox(width: 4),
                                      Text(
                                        video.likesCount.toString(),
                                        style: const TextStyle(color: Colors.white, fontSize: 10),
                                      ),
                                    ],
                                  )
                                ],
                              ),
                            ),
                          ],
                        ),
                      );
                    },
                  ),
          ],
        ),
      ),
    );
  }
}
